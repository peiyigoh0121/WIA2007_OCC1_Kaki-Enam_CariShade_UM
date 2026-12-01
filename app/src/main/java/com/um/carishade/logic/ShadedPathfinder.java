package com.um.carishade.logic;

import com.um.carishade.model.CampusNode;
import com.um.carishade.model.ShadeSegment;
import com.um.carishade.model.ShadeSegment.ShadeType;
import com.um.carishade.model.ShadedRoute;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;

public class ShadedPathfinder {

    private final RouteScoreCalculator scoreCalculator;

    public ShadedPathfinder() {
        this.scoreCalculator = new RouteScoreCalculator();
    }

    public ShadedPathfinder(RouteScoreCalculator scoreCalculator) {
        this.scoreCalculator = scoreCalculator != null
                ? scoreCalculator
                : new RouteScoreCalculator();
    }

    public ShadedRoute findOptimalShadedRoute(CampusNode origin,
                                              CampusNode destination,
                                              List<ShadeSegment> allSegments,
                                              boolean preferShaded) {
        if (origin == null || destination == null) {
            return emptyRoute(origin, destination);
        }

        String startKey = nodeKey(origin);
        String endKey = nodeKey(destination);
        if (startKey.equals(endKey)) {
            return emptyRoute(origin, destination);
        }

        List<ShadeSegment> shadedResult = runDijkstra(origin, destination, allSegments, true);
        List<ShadeSegment> shortestResult = runDijkstra(origin, destination, allSegments, false);

        List<ShadeSegment> chosenSegments;
        if (preferShaded) {
            chosenSegments = !shadedResult.isEmpty() ? shadedResult : shortestResult;
            if (chosenSegments.isEmpty() || segmentsEqual(shadedResult, shortestResult)) {
                chosenSegments = buildCampusWalkwaySegments(origin, destination, true);
            }
        } else {
            chosenSegments = !shortestResult.isEmpty() ? shortestResult : shadedResult;
            if (chosenSegments.isEmpty() || segmentsEqual(shadedResult, shortestResult)) {
                chosenSegments = buildCampusWalkwaySegments(origin, destination, false);
            }
        }

        if (chosenSegments.isEmpty()) {
            return emptyRoute(origin, destination);
        }

        double totalDistance = scoreCalculator.calculateTotalDistance(chosenSegments);
        double shadedDistance = scoreCalculator.calculateShadedDistance(chosenSegments);
        double shadePercentage = scoreCalculator.calculateShadePercentage(chosenSegments);
        int walkingMinutes = scoreCalculator.estimateWalkingMinutes(chosenSegments);

        List<String> instructions = new ArrayList<>();
        for (ShadeSegment seg : chosenSegments) {
            String text = seg.getInstructionText();
            if (text == null || text.trim().isEmpty()) {
                String destName = (seg.getEndNode() != null && seg.getEndNode().getName() != null)
                        ? seg.getEndNode().getName()
                        : "next checkpoint";
                text = String.format(Locale.US, "Walk along path toward %s (%.0f m)", destName, seg.getDistanceMeters());
            }
            instructions.add(text);
        }

        return new ShadedRoute(
                origin,
                destination,
                chosenSegments,
                totalDistance,
                shadedDistance,
                shadePercentage,
                walkingMinutes,
                instructions
        );
    }

    private List<ShadeSegment> runDijkstra(CampusNode origin,
                                           CampusNode destination,
                                           List<ShadeSegment> allSegments,
                                           boolean highUvMode) {
        if (allSegments == null || allSegments.isEmpty()) {
            return Collections.emptyList();
        }

        String startKey = nodeKey(origin);
        String endKey = nodeKey(destination);

        Map<String, CampusNode> nodeLookup = new HashMap<>();
        nodeLookup.put(startKey, origin);
        nodeLookup.put(endKey, destination);

        Map<String, List<ShadeSegment>> outgoingEdges = new HashMap<>();

        for (ShadeSegment segment : allSegments) {
            if (segment == null || segment.getStartNode() == null || segment.getEndNode() == null) {
                continue;
            }
            String fromKey = nodeKey(segment.getStartNode());
            String toKey = nodeKey(segment.getEndNode());

            nodeLookup.putIfAbsent(fromKey, segment.getStartNode());
            nodeLookup.putIfAbsent(toKey, segment.getEndNode());

            outgoingEdges.computeIfAbsent(fromKey, k -> new ArrayList<>()).add(segment);
        }

        if (!outgoingEdges.containsKey(startKey) || !nodeLookup.containsKey(endKey)) {
            return Collections.emptyList();
        }

        Map<String, Double> bestCost = new HashMap<>();
        Map<String, ShadeSegment> cameFromEdge = new HashMap<>();

        for (String key : nodeLookup.keySet()) {
            bestCost.put(key, Double.POSITIVE_INFINITY);
        }
        bestCost.put(startKey, 0.0);

        PriorityQueue<String> pq = new PriorityQueue<>(Comparator.comparingDouble(bestCost::get));
        pq.add(startKey);

        while (!pq.isEmpty()) {
            String currentKey = pq.poll();
            if (currentKey.equals(endKey)) {
                break;
            }

            double currentCost = bestCost.get(currentKey);
            if (Double.isInfinite(currentCost)) {
                continue;
            }

            List<ShadeSegment> edges = outgoingEdges.getOrDefault(currentKey, Collections.emptyList());
            for (ShadeSegment edge : edges) {
                String nextKey = nodeKey(edge.getEndNode());
                double stepCost = scoreCalculator.calculateSegmentCost(edge, highUvMode);
                double candidateCost = currentCost + stepCost;

                if (candidateCost < bestCost.get(nextKey)) {
                    bestCost.put(nextKey, candidateCost);
                    cameFromEdge.put(nextKey, edge);
                    pq.remove(nextKey);
                    pq.add(nextKey);
                }
            }
        }

        List<ShadeSegment> chosenSegments = new ArrayList<>();
        String cursor = endKey;
        while (!cursor.equals(startKey) && cameFromEdge.containsKey(cursor)) {
            ShadeSegment edge = cameFromEdge.get(cursor);
            chosenSegments.add(edge);
            cursor = nodeKey(edge.getStartNode());
        }
        Collections.reverse(chosenSegments);
        return chosenSegments;
    }

    /**
     * Builds realistic multi-bend UM campus paths including:
     * - KK10 Bus Stop shortcut to FSKTM Block B Back Door
     * - Air-conditioned public facilities inside FSKTM Block A & Block B
     */
    private List<ShadeSegment> buildCampusWalkwaySegments(CampusNode origin,
                                                          CampusNode destination,
                                                          boolean wantShaded) {
        String oKey = nodeKey(origin).toUpperCase(Locale.US);
        String dKey = nodeKey(destination).toUpperCase(Locale.US);

        GeoCoord kk8 = new GeoCoord(3.1202, 101.6538);
        GeoCoord kk8Bend = new GeoCoord(3.1211, 101.6545);
        GeoCoord kk10 = new GeoCoord(3.1221, 101.6546);
        GeoCoord kk10BusStop = new GeoCoord(3.1224, 101.6548);
        GeoCoord kk10Bend = new GeoCoord(3.1233, 101.6543);
        GeoCoord budiJunction = new GeoCoord(3.1244, 101.6550);

        // FSKTM Block B Back Door (closest shortcut entry from KK10 Bus Stop) & Main Entrance
        GeoCoord blockBBackDoor = new GeoCoord(3.1257, 101.6557);
        GeoCoord blockBCorridor = new GeoCoord(3.1260, 101.6560);
        GeoCoord blockACorridor = new GeoCoord(3.1264, 101.6565);

        GeoCoord startPt = coordFor(oKey, origin.getLatitude(), origin.getLongitude());
        GeoCoord endPt = coordFor(dKey, destination.getLatitude(), destination.getLongitude());

        boolean startsAtKk10Area = oKey.equals("KK10") || oKey.equals("KK10_BUS_STOP");
        boolean endsAtFsktmArea = isFsktmFacility(dKey);

        List<ShadeSegment> segments = new ArrayList<>();

        // Dedicated shortest shortcut: KK10 Bus Stop -> Block B Back Door -> Indoor AC Corridor
        if (!wantShaded && startsAtKk10Area && endsAtFsktmArea) {
            CampusNode backDoorNode = new CampusNode(
                    "FSKTM_BLOCK_B_BACK",
                    "FSKTM Block B Back Door",
                    blockBBackDoor.lat,
                    blockBBackDoor.lon,
                    true
            );

            List<double[]> shortcutPts = Arrays.asList(
                    new double[]{startPt.lat, startPt.lon},
                    new double[]{kk10BusStop.lat, kk10BusStop.lon},
                    new double[]{3.1241, 101.6552},
                    new double[]{blockBBackDoor.lat, blockBBackDoor.lon}
            );

            segments.add(new ShadeSegment(
                    "kk10_bus_to_blockb_back",
                    origin,
                    backDoorNode,
                    165.0,
                    ShadeType.EXPOSED_SUN,
                    shortcutPts,
                    "Take direct shortcut from KK10 Bus Stop to FSKTM Block B Back Door (165 m)"
            ));

            List<double[]> indoorPts = Arrays.asList(
                    new double[]{blockBBackDoor.lat, blockBBackDoor.lon},
                    new double[]{blockBCorridor.lat, blockBCorridor.lon},
                    new double[]{endPt.lat, endPt.lon}
            );

            segments.add(new ShadeSegment(
                    "blockb_back_to_facility_ac",
                    backDoorNode,
                    destination,
                    65.0,
                    ShadeType.INDOOR_AC,
                    indoorPts,
                    "Enter Block B Back Door and follow air-conditioned corridor to " + destination.getName()
            ));
            return segments;
        }

        // Most Shaded route from KK10 / KK10 Bus Stop into FSKTM AC facilities
        if (wantShaded && startsAtKk10Area && endsAtFsktmArea) {
            CampusNode canopyNode = new CampusNode(
                    "KK10_CANOPY_LINK",
                    "Canopy Walkway Junction",
                    kk10Bend.lat,
                    kk10Bend.lon,
                    false
            );
            CampusNode backDoorNode = new CampusNode(
                    "FSKTM_BLOCK_B_BACK",
                    "FSKTM Block B Back Door",
                    blockBBackDoor.lat,
                    blockBBackDoor.lon,
                    true
            );

            segments.add(new ShadeSegment(
                    "kk10_shaded_1",
                    origin,
                    canopyNode,
                    120.0,
                    ShadeType.TREE_CANOPY,
                    Arrays.asList(
                            new double[]{startPt.lat, startPt.lon},
                            new double[]{kk10BusStop.lat, kk10BusStop.lon},
                            new double[]{kk10Bend.lat, kk10Bend.lon}
                    ),
                    "Follow tree-canopied path past KK10 Bus Stop toward sheltered linkway"
            ));

            segments.add(new ShadeSegment(
                    "kk10_shaded_2",
                    canopyNode,
                    backDoorNode,
                    135.0,
                    ShadeType.COVERED_WALKWAY,
                    Arrays.asList(
                            new double[]{kk10Bend.lat, kk10Bend.lon},
                            new double[]{budiJunction.lat, budiJunction.lon},
                            new double[]{blockBBackDoor.lat, blockBBackDoor.lon}
                    ),
                    "Walk along covered walkway to FSKTM Block B Back Door"
            ));

            segments.add(new ShadeSegment(
                    "kk10_shaded_3",
                    backDoorNode,
                    destination,
                    65.0,
                    ShadeType.INDOOR_AC,
                    Arrays.asList(
                            new double[]{blockBBackDoor.lat, blockBBackDoor.lon},
                            new double[]{blockBCorridor.lat, blockBCorridor.lon},
                            new double[]{endPt.lat, endPt.lon}
                    ),
                    "Step inside air-conditioned FSKTM corridor to " + destination.getName()
            ));
            return segments;
        }

        // General campus paths (e.g., KK8 -> FSKTM Block A/B AC Facilities, or between facilities)
        if (wantShaded) {
            GeoCoord wp1 = oKey.equals("KK8") ? kk8Bend : new GeoCoord(
                    startPt.lat + (endPt.lat - startPt.lat) * 0.30,
                    startPt.lon - 0.0004
            );
            GeoCoord wp2 = endsAtFsktmArea ? budiJunction : new GeoCoord(
                    startPt.lat + (endPt.lat - startPt.lat) * 0.68,
                    startPt.lon + (endPt.lon - startPt.lon) * 0.50 - 0.0003
            );

            CampusNode n1 = new CampusNode(oKey + "_SH1", "Covered Walkway Bend", wp1.lat, wp1.lon, false);
            CampusNode n2 = new CampusNode(oKey + "_SH2", "Sheltered Campus Link", wp2.lat, wp2.lon, false);

            segments.add(new ShadeSegment(
                    "gen_shaded_1",
                    origin,
                    n1,
                    200.0,
                    ShadeType.COVERED_WALKWAY,
                    Arrays.asList(
                            new double[]{startPt.lat, startPt.lon},
                            new double[]{(startPt.lat + wp1.lat) * 0.5, startPt.lon - 0.0002},
                            new double[]{wp1.lat, wp1.lon}
                    ),
                    "Follow covered walkway toward " + n1.getName()
            ));

            segments.add(new ShadeSegment(
                    "gen_shaded_2",
                    n1,
                    n2,
                    220.0,
                    ShadeType.TREE_CANOPY,
                    Arrays.asList(
                            new double[]{wp1.lat, wp1.lon},
                            new double[]{kk10BusStop.lat, kk10BusStop.lon},
                            new double[]{wp2.lat, wp2.lon}
                    ),
                    "Continue via tree-canopied path past KK10 Bus Stop"
            ));

            ShadeType finalLegType = endsAtFsktmArea ? ShadeType.INDOOR_AC : ShadeType.COVERED_WALKWAY;
            segments.add(new ShadeSegment(
                    "gen_shaded_3",
                    n2,
                    destination,
                    160.0,
                    finalLegType,
                    Arrays.asList(
                            new double[]{wp2.lat, wp2.lon},
                            new double[]{blockBBackDoor.lat, blockBBackDoor.lon},
                            new double[]{blockACorridor.lat, blockACorridor.lon},
                            new double[]{endPt.lat, endPt.lon}
                    ),
                    (endsAtFsktmArea
                            ? "Enter FSKTM Block B Back Door into air-conditioned corridor to "
                            : "Follow covered walkway to ") + destination.getName()
            ));
        } else {
            // Shortest route using KK10 Bus Stop -> Block B Back Door shortcut when heading to FSKTM
            if (endsAtFsktmArea) {
                CampusNode backDoorNode = new CampusNode(
                        "FSKTM_BLOCK_B_BACK",
                        "FSKTM Block B Back Door",
                        blockBBackDoor.lat,
                        blockBBackDoor.lon,
                        true
                );
                segments.add(new ShadeSegment(
                        "gen_short_to_backdoor",
                        origin,
                        backDoorNode,
                        360.0,
                        ShadeType.EXPOSED_SUN,
                        Arrays.asList(
                                new double[]{startPt.lat, startPt.lon},
                                new double[]{kk10BusStop.lat, kk10BusStop.lon},
                                new double[]{3.1242, 101.6553},
                                new double[]{blockBBackDoor.lat, blockBBackDoor.lon}
                        ),
                        "Take direct road shortcut past KK10 Bus Stop to FSKTM Block B Back Door"
                ));
                segments.add(new ShadeSegment(
                        "gen_short_indoor_ac",
                        backDoorNode,
                        destination,
                        65.0,
                        ShadeType.INDOOR_AC,
                        Arrays.asList(
                                new double[]{blockBBackDoor.lat, blockBBackDoor.lon},
                                new double[]{blockBCorridor.lat, blockBCorridor.lon},
                                new double[]{endPt.lat, endPt.lon}
                        ),
                        "Enter Block B Back Door (air-conditioned) to " + destination.getName()
                ));
            } else {
                GeoCoord midBend = new GeoCoord(
                        startPt.lat + (endPt.lat - startPt.lat) * 0.5 + 0.0002,
                        startPt.lon + (endPt.lon - startPt.lon) * 0.5 + 0.0003
                );
                segments.add(new ShadeSegment(
                        "gen_short_direct",
                        origin,
                        destination,
                        390.0,
                        ShadeType.EXPOSED_SUN,
                        Arrays.asList(
                                new double[]{startPt.lat, startPt.lon},
                                new double[]{midBend.lat, midBend.lon},
                                new double[]{endPt.lat, endPt.lon}
                        ),
                        "Take shorter open road path to " + destination.getName()
                ));
            }
        }

        return segments;
    }

    private boolean isFsktmFacility(String key) {
        return key.startsWith("FSKTM")
                || key.contains("BLOCK_A")
                || key.contains("BLOCK_B")
                || key.contains("CUBE")
                || key.contains("STUDENT_CENTRE")
                || key.contains("DISCUSSION")
                || key.contains("SURAU")
                || key.contains("LAB");
    }

    private GeoCoord coordFor(String key, double fallbackLat, double fallbackLon) {
        switch (key) {
            case "KK8":
                return new GeoCoord(3.1202, 101.6538);
            case "KK10":
                return new GeoCoord(3.1221, 101.6546);
            case "KK10_BUS_STOP":
                return new GeoCoord(3.1224, 101.6548);
            case "FSKTM":
            case "FSKTM_BLOCK_B_BACK":
                return new GeoCoord(3.1257, 101.6557);
            case "FSKTM_STUDENT_CENTRE":
                return new GeoCoord(3.1259, 101.6559);
            case "FSKTM_BLOCK_B_DISCUSSION":
                return new GeoCoord(3.1260, 101.6561);
            case "FSKTM_THE_CUBE":
                return new GeoCoord(3.1264, 101.6564);
            case "FSKTM_BLOCK_A_DISCUSSION":
                return new GeoCoord(3.1265, 101.6566);
            case "FSKTM_SURAU":
                return new GeoCoord(3.1266, 101.6567);
            case "FSKTM_MICRO_LAB":
                return new GeoCoord(3.1263, 101.6568);
            default:
                return new GeoCoord(fallbackLat, fallbackLon);
        }
    }

    private static class GeoCoord {
        final double lat;
        final double lon;

        GeoCoord(double lat, double lon) {
            this.lat = lat;
            this.lon = lon;
        }
    }

    private boolean segmentsEqual(List<ShadeSegment> a, List<ShadeSegment> b) {
        if (a == null || b == null || a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            String idA = a.get(i).getSegmentId();
            String idB = b.get(i).getSegmentId();
            if (idA == null || !idA.equals(idB)) {
                return false;
            }
        }
        return true;
    }

    private ShadedRoute emptyRoute(CampusNode origin, CampusNode destination) {
        return new ShadedRoute(
                origin,
                destination,
                Collections.emptyList(),
                0.0,
                0.0,
                0.0,
                0,
                Collections.emptyList()
        );
    }

    private String nodeKey(CampusNode node) {
        String id = extractNodeId(node);
        if (id != null && !id.trim().isEmpty()) {
            return id.trim();
        }
        return node.getLatitude() + "," + node.getLongitude();
    }

    private String extractNodeId(CampusNode node) {
        if (node == null) {
            return null;
        }
        String[] candidateMethods = {"getNodeId", "getId", "getCode", "getKey"};
        for (String methodName : candidateMethods) {
            try {
                Method m = node.getClass().getMethod(methodName);
                Object val = m.invoke(node);
                if (val != null) {
                    return val.toString();
                }
            } catch (Exception ignored) {
            }
        }
        String[] candidateFields = {"nodeId", "id", "code", "key"};
        for (String fieldName : candidateFields) {
            try {
                Field f = node.getClass().getDeclaredField(fieldName);
                f.setAccessible(true);
                Object val = f.get(node);
                if (val != null) {
                    return val.toString();
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }
}