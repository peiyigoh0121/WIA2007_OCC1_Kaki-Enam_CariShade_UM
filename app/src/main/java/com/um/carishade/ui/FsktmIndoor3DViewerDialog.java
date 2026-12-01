package com.um.carishade.ui;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class FsktmIndoor3DViewerDialog {

    private static final int THEME_GREEN = Color.parseColor("#2E7D32");

    private static class IndoorRoomSpec {
        final String id;
        final String buttonLabel;
        final String floorLabel;
        final String inboundGuide;
        final String outboundGuide;
        final List<double[]> inboundPath; // [x, y, z] from Block B Entry into room

        IndoorRoomSpec(String id, String buttonLabel, String floorLabel,
                       String inboundGuide, String outboundGuide, List<double[]> inboundPath) {
            this.id = id;
            this.buttonLabel = buttonLabel;
            this.floorLabel = floorLabel;
            this.inboundGuide = inboundGuide;
            this.outboundGuide = outboundGuide;
            this.inboundPath = inboundPath;
        }
    }

    public static void show(Context context, String locationId) {
        show(context, locationId, false);
    }

    @SuppressLint("SetJavaScriptEnabled")
    public static void show(Context context, String locationId, boolean isExitDirection) {
        Map<String, IndoorRoomSpec> specs = buildRoomSpecs();
        String initialId = specs.containsKey(locationId) ? locationId : "FSKTM_STUDENT_CENTRE";

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#F4F8F4"));

        // Header
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(context, 16), dp(context, 14), dp(context, 16), dp(context, 10));
        header.setBackgroundColor(Color.parseColor("#E8F5E9"));

        TextView tvTitle = new TextView(context);
        tvTitle.setText(isExitDirection
                ? "🏢 FSKTM Block B & Block A · 3D Exit Guide"
                : "🏢 FSKTM Block B & Block A · 3D Indoor AC Guide");
        tvTitle.setTextColor(THEME_GREEN);
        tvTitle.setTextSize(15f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        header.addView(tvTitle);

        TextView tvGuide = new TextView(context);
        tvGuide.setTextColor(Color.parseColor("#263238"));
        tvGuide.setTextSize(12.5f);
        LinearLayout.LayoutParams guideParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        guideParams.topMargin = dp(context, 4);
        tvGuide.setLayoutParams(guideParams);
        header.addView(tvGuide);

        root.addView(header);

        // 3D WebView Canvas
        WebView webView = new WebView(context);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        webView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 290)));
        root.addView(webView);

        // Room selector chips
        HorizontalScrollView chipScroll = new HorizontalScrollView(context);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.setPadding(dp(context, 12), dp(context, 10), dp(context, 12), dp(context, 6));

        LinearLayout chipRow = new LinearLayout(context);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipScroll.addView(chipRow);
        root.addView(chipScroll);

        final Map<String, MaterialButton> chipButtons = new LinkedHashMap<>();

        Runnable[] selectRoomHolder = new Runnable[1];
        for (IndoorRoomSpec spec : specs.values()) {
            MaterialButton chip = new MaterialButton(context, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            chip.setText(spec.buttonLabel);
            chip.setTextSize(11f);
            chip.setCornerRadius(dp(context, 18));
            chip.setMinimumHeight(dp(context, 34));
            chip.setPadding(dp(context, 12), 0, dp(context, 12), 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(dp(context, 6));
            chip.setLayoutParams(lp);
            chipButtons.put(spec.id, chip);
            chipRow.addView(chip);

            chip.setOnClickListener(v -> {
                updateRoomSelection(spec, isExitDirection, tvGuide, webView, chipButtons);
            });
        }

        // Footer
        LinearLayout footer = new LinearLayout(context);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        footer.setPadding(dp(context, 14), dp(context, 6), dp(context, 14), dp(context, 12));

        TextView tvHint = new TextView(context);
        tvHint.setText(isExitDirection
                ? "Drag to rotate 3D · Red dot exits downstairs to Block B Entry"
                : "Drag to rotate 3D · Tap any [AC] room below");
        tvHint.setTextSize(11.5f);
        tvHint.setTextColor(Color.parseColor("#37474F"));
        tvHint.setTypeface(null, Typeface.BOLD);
        tvHint.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        footer.addView(tvHint);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(root)
                .create();

        MaterialButton btnClose = new MaterialButton(context);
        btnClose.setText("Close");
        btnClose.setTextColor(Color.WHITE);
        btnClose.setBackgroundColor(THEME_GREEN);
        btnClose.setCornerRadius(dp(context, 10));
        btnClose.setOnClickListener(v -> dialog.dismiss());
        footer.addView(btnClose);
        root.addView(footer);

        // Load initial HTML and select room
        webView.loadDataWithBaseURL(null, build3DHtml(specs.get(initialId), isExitDirection),
                "text/html", "UTF-8", null);
        updateRoomSelection(specs.get(initialId), isExitDirection, tvGuide, null, chipButtons);

        dialog.show();
    }

    private static void updateRoomSelection(IndoorRoomSpec spec,
                                            boolean isExitDirection,
                                            TextView tvGuide,
                                            WebView webView,
                                            Map<String, MaterialButton> chipButtons) {
        if (spec == null) return;
        String guideText = isExitDirection ? spec.outboundGuide : spec.inboundGuide;
        tvGuide.setText(spec.floorLabel + " — " + guideText);

        for (Map.Entry<String, MaterialButton> entry : chipButtons.entrySet()) {
            boolean active = entry.getKey().equals(spec.id);
            MaterialButton btn = entry.getValue();
            btn.setBackgroundColor(active ? THEME_GREEN : Color.WHITE);
            btn.setTextColor(active ? Color.WHITE : THEME_GREEN);
        }

        if (webView != null) {
            String jsPath = buildPathJsonArray(spec.inboundPath, isExitDirection);
            webView.evaluateJavascript("if(window.setActiveRoute){window.setActiveRoute(" + jsPath + ");}", null);
        }
    }

    private static String buildPathJsonArray(List<double[]> inboundPath, boolean reverseForExit) {
        List<double[]> pts = new ArrayList<>(inboundPath);
        if (reverseForExit) {
            Collections.reverse(pts);
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < pts.size(); i++) {
            double[] p = pts.get(i);
            if (i > 0) sb.append(",");
            sb.append(String.format(Locale.US, "[%.2f,%.2f,%.2f]", p[0], p[1], p[2]));
        }
        sb.append("]");
        return sb.toString();
    }

    private static Map<String, IndoorRoomSpec> buildRoomSpecs() {
        Map<String, IndoorRoomSpec> map = new LinkedHashMap<>();

        List<double[]> entryPath = new ArrayList<>();
        entryPath.add(new double[]{-1.8, 0.0, 2.2});
        entryPath.add(new double[]{-1.8, 0.0, 1.5});
        map.put("FSKTM_BLOCK_B_BACK", new IndoorRoomSpec(
                "FSKTM_BLOCK_B_BACK",
                "🚪 Block B Entry",
                "Block B · Ground (G/F)",
                "1. Enter via FSKTM Block B Back Door into the shaded ground lobby.",
                "1. Exit through FSKTM Block B Back Door to join the shaded outdoor path.",
                entryPath
        ));

        List<double[]> studentCentrePath = new ArrayList<>();
        studentCentrePath.add(new double[]{-1.8, 0.0, 2.2});
        studentCentrePath.add(new double[]{-1.8, 0.0, 1.3});
        studentCentrePath.add(new double[]{-2.2, 0.0, 0.5});
        map.put("FSKTM_STUDENT_CENTRE", new IndoorRoomSpec(
                "FSKTM_STUDENT_CENTRE",
                "❄ Student Centre (B)",
                "Block B · Ground (G/F)",
                "1. Enter Block B Back Door and walk 15 m straight ahead. 2. Turn left through the glass doors into Block B Student Centre [AC].",
                "1. Exit Block B Student Centre [AC] glass doors into the ground lobby. 2. Walk 15 m straight out through Block B Back Door.",
                studentCentrePath
        ));

        List<double[]> blockBDiscussionPath = new ArrayList<>();
        blockBDiscussionPath.add(new double[]{-1.8, 0.0, 2.2});
        blockBDiscussionPath.add(new double[]{-1.8, 0.0, 1.1});
        blockBDiscussionPath.add(new double[]{-2.3, 1.1, 0.2});
        blockBDiscussionPath.add(new double[]{-2.5, 1.1, -0.8});
        map.put("FSKTM_BLOCK_B_DISCUSSION", new IndoorRoomSpec(
                "FSKTM_BLOCK_B_DISCUSSION",
                "❄ Block B Discussion",
                "Block B · 1F ↔ G/F",
                "1. From Block B lobby, take the central stairs/lift up 1 floor (1F). 2. Walk along the air-conditioned corridor to Block B Discussion Area [AC].",
                "1. Leave Block B Discussion Area [AC] and take the central stairs/lift downstairs to Ground (G/F). 2. Walk through Block B lobby and exit via Block B Back Door.",
                blockBDiscussionPath
        ));

        List<double[]> cubePath = new ArrayList<>();
        cubePath.add(new double[]{-1.8, 0.0, 2.2});
        cubePath.add(new double[]{-1.6, 0.0, 0.8});
        cubePath.add(new double[]{0.0, 0.0, 0.2});
        cubePath.add(new double[]{1.6, 0.0, 0.4});
        map.put("FSKTM_THE_CUBE", new IndoorRoomSpec(
                "FSKTM_THE_CUBE",
                "❄ The CUBE Lounge (A)",
                "Block A · Ground (G/F)",
                "1. Walk through Block B ground lobby across the covered linkway to Block A. 2. Enter The CUBE Lounge [AC] on the ground floor.",
                "1. Exit The CUBE Lounge [AC] on Block A Ground (G/F) and cross the covered linkway back to Block B. 2. Exit via Block B Back Door.",
                cubePath
        ));

        List<double[]> blockADiscussionPath = new ArrayList<>();
        blockADiscussionPath.add(new double[]{-1.8, 0.0, 2.2});
        blockADiscussionPath.add(new double[]{-1.6, 0.0, 0.8});
        blockADiscussionPath.add(new double[]{0.0, 0.0, 0.2});
        blockADiscussionPath.add(new double[]{1.7, 0.0, -0.3});
        blockADiscussionPath.add(new double[]{1.8, 1.1, -0.9});
        map.put("FSKTM_BLOCK_A_DISCUSSION", new IndoorRoomSpec(
                "FSKTM_BLOCK_A_DISCUSSION",
                "❄ Block A Discussion",
                "Block A · 1F ↔ G/F",
                "1. Cross the covered linkway from Block B to Block A. 2. Take Block A stairs/lift up to 1F to reach Discussion Room [AC].",
                "1. Leave Block A Discussion Room (1F) and take the stairs/lift downstairs to Ground (G/F). 2. Cross the covered linkway to Block B and exit via Block B Back Door.",
                blockADiscussionPath
        ));

        List<double[]> surauPath = new ArrayList<>();
        surauPath.add(new double[]{-1.8, 0.0, 2.2});
        surauPath.add(new double[]{-1.6, 0.0, 0.8});
        surauPath.add(new double[]{0.0, 0.0, 0.2});
        surauPath.add(new double[]{1.7, 0.0, -0.4});
        surauPath.add(new double[]{1.8, 1.6, -1.4});
        map.put("FSKTM_SURAU", new IndoorRoomSpec(
                "FSKTM_SURAU",
                "❄ Surau Block A",
                "Block A · 1F/2F ↔ G/F",
                "1. Cross the covered linkway to Block A. 2. Take the stairs/lift upstairs to the Surau [AC].",
                "1. Leave Surau Block A and take the stairs/lift downstairs to Ground (G/F). 2. Cross the covered linkway to Block B and exit via Block B Back Door.",
                surauPath
        ));

        List<double[]> microLabPath = new ArrayList<>();
        microLabPath.add(new double[]{-1.8, 0.0, 2.2});
        microLabPath.add(new double[]{-1.6, 0.0, 0.8});
        microLabPath.add(new double[]{0.0, 0.0, 0.2});
        microLabPath.add(new double[]{1.7, 0.0, -0.4});
        microLabPath.add(new double[]{1.8, 2.1, -1.6});
        map.put("FSKTM_MICRO_LAB", new IndoorRoomSpec(
                "FSKTM_MICRO_LAB",
                "❄ Micro Labs MM1/MM2",
                "Block A · 2F ↔ G/F",
                "1. Cross the covered linkway to Block A. 2. Take the stairs/lift upstairs to 2F for Micro Labs MM1/MM2 [AC].",
                "1. Leave Micro Labs MM1/MM2 (2F) and take the stairs/lift downstairs to Ground (G/F). 2. Cross the covered linkway to Block B and exit via Block B Back Door.",
                microLabPath
        ));

        return map;
    }

    private static String build3DHtml(IndoorRoomSpec initialSpec, boolean isExitDirection) {
        String initialPathJson = buildPathJsonArray(initialSpec.inboundPath, isExitDirection);
        return "<!DOCTYPE html><html><head><meta name='viewport' content='width=device-width,initial-scale=1.0,user-scalable=no'>"
                + "<style>html,body{margin:0;padding:0;width:100%;height:100%;overflow:hidden;background:#1E3A26;touch-action:none;}"
                + "canvas{width:100%;height:100%;display:block;}</style></head><body><canvas id='c'></canvas><script>"
                + "const canvas=document.getElementById('c');const ctx=canvas.getContext('2d');"
                + "let yaw=0.62,pitch=0.46,dragging=false,lx=0,ly=0,progress=0;"
                + "let activeRoute=" + initialPathJson + ";"
                + "window.setActiveRoute=function(pts){activeRoute=pts;progress=0;};"
                + "function resize(){canvas.width=canvas.clientWidth*devicePixelRatio;canvas.height=canvas.clientHeight*devicePixelRatio;}"
                + "window.addEventListener('resize',resize);resize();"
                + "canvas.addEventListener('pointerdown',e=>{dragging=true;lx=e.clientX;ly=e.clientY;});"
                + "window.addEventListener('pointermove',e=>{if(!dragging)return;yaw+=(e.clientX-lx)*0.01;pitch=Math.max(0.15,Math.min(1.2,pitch+(e.clientY-ly)*0.008));lx=e.clientX;ly=e.clientY;});"
                + "window.addEventListener('pointerup',()=>{dragging=false;});"
                + "function proj(x,y,z){"
                + "const cy=Math.cos(yaw),sy=Math.sin(yaw);const rx=x*cy-z*sy,rz=x*sy+z*cy;"
                + "const cp=Math.cos(pitch),sp=Math.sin(pitch);const ry=y*cp-rz*sp,rz2=y*sp+rz*cp;"
                + "const scale=Math.min(canvas.width,canvas.height)*0.17;"
                + "return [canvas.width*0.5+rx*scale,canvas.height*0.58-ry*scale];}"
                + "function drawBox(x,y,z,w,h,d,stroke,fill,label){"
                + "const c=[[x-w/2,y,z-d/2],[x+w/2,y,z-d/2],[x+w/2,y,z+d/2],[x-w/2,y,z+d/2],"
                + "[x-w/2,y+h,z-d/2],[x+w/2,y+h,z-d/2],[x+w/2,y+h,z+d/2],[x-w/2,y+h,z+d/2]].map(p=>proj(p[0],p[1],p[2]));"
                + "const edges=[[0,1],[1,2],[2,3],[3,0],[4,5],[5,6],[6,7],[7,4],[0,4],[1,5],[2,6],[3,7]];"
                + "ctx.fillStyle=fill;ctx.beginPath();ctx.moveTo(c[4][0],c[4][1]);ctx.lineTo(c[5][0],c[5][1]);ctx.lineTo(c[6][0],c[6][1]);ctx.lineTo(c[7][0],c[7][1]);ctx.closePath();ctx.fill();"
                + "ctx.strokeStyle=stroke;ctx.lineWidth=1.5*devicePixelRatio;"
                + "edges.forEach(e=>{ctx.beginPath();ctx.moveTo(c[e[0]][0],c[e[0]][1]);ctx.lineTo(c[e[1]][0],c[e[1]][1]);ctx.stroke();});"
                + "if(label){const top=proj(x,y+h+0.12,z);ctx.fillStyle='#E8F5E9';ctx.font=(10*devicePixelRatio)+'px sans-serif';ctx.fillText(label,top[0]-32*devicePixelRatio,top[1]);}}"
                + "function loop(){"
                + "ctx.clearRect(0,0,canvas.width,canvas.height);"
                + "drawBox(0,-0.02,0,6.6,0.02,5.2,'rgba(165,214,167,0.35)','rgba(46,125,50,0.12)','');"
                + "drawBox(-1.8,0,1.7,1.1,0.75,1.0,'#81C784','rgba(129,199,132,0.18)','🚪 Block B Entry');"
                + "drawBox(-2.2,0,0.4,1.3,0.85,1.1,'#4FC3F7','rgba(79,195,247,0.22)','❄ Student Centre (B)');"
                + "drawBox(-2.4,1.05,-0.8,1.4,0.9,1.2,'#4FC3F7','rgba(79,195,247,0.22)','❄ Block B Discussion');"
                + "drawBox(0.0,0,0.2,1.6,0.55,0.6,'#A5D6A7','rgba(165,214,167,0.2)','Covered Linkway');"
                + "drawBox(1.6,0,0.4,1.5,0.85,1.2,'#4FC3F7','rgba(79,195,247,0.22)','❄ The CUBE Lounge (A)');"
                + "drawBox(1.8,1.05,-0.9,1.5,0.85,1.2,'#4FC3F7','rgba(79,195,247,0.22)','❄ Block A Discussion');"
                + "drawBox(1.8,1.55,-1.4,1.4,0.75,1.1,'#4FC3F7','rgba(79,195,247,0.22)','❄ Surau Block A');"
                + "drawBox(1.8,2.05,-1.6,1.5,0.8,1.2,'#4FC3F7','rgba(79,195,247,0.22)','❄ Micro Labs MM1/MM2');"
                + "if(activeRoute && activeRoute.length>1){"
                + "const screenPts=activeRoute.map(p=>proj(p[0],p[1]+0.25,p[2]));"
                + "ctx.strokeStyle='#FFD54F';ctx.lineWidth=4*devicePixelRatio;ctx.lineCap='round';ctx.lineJoin='round';"
                + "ctx.beginPath();ctx.moveTo(screenPts[0][0],screenPts[0][1]);"
                + "for(let i=1;i<screenPts.length;i++)ctx.lineTo(screenPts[i][0],screenPts[i][1]);ctx.stroke();"
                + "progress=(progress+0.008)%1;"
                + "const segTotal=screenPts.length-1;const scaled=progress*segTotal;"
                + "const idx=Math.min(segTotal-1,Math.floor(scaled));const t=scaled-idx;"
                + "const dx=screenPts[idx][0]+(screenPts[idx+1][0]-screenPts[idx][0])*t;"
                + "const dy=screenPts[idx][1]+(screenPts[idx+1][1]-screenPts[idx][1])*t;"
                + "ctx.fillStyle='#FF5252';ctx.beginPath();ctx.arc(dx,dy,6.5*devicePixelRatio,0,Math.PI*2);ctx.fill();"
                + "ctx.strokeStyle='#FFFFFF';ctx.lineWidth=2*devicePixelRatio;ctx.stroke();}"
                + "requestAnimationFrame(loop);}loop();"
                + "</script></body></html>";
    }

    private static int dp(Context ctx, int val) {
        return Math.round(val * ctx.getResources().getDisplayMetrics().density);
    }
}