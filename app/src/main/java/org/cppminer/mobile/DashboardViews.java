package org.cppminer.mobile;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import com.google.android.material.color.MaterialColors;
import java.util.Locale;

final class DashboardViews {
    private static int dp(Context c,float x){return Math.round(x*c.getResources().getDisplayMetrics().density);}
    private static int color(View v,int attr,int fallback){return MaterialColors.getColor(v,attr,fallback);}
    static final class RateChart extends View {
        private final double[] data=new double[4096];
        private final long[] times=new long[data.length];
        private boolean nativeMode=false,compact=false;
        private long revision=0,mirroredRevision=-1;
        private int windowSeconds=60;
        void setWindowSeconds(int seconds){windowSeconds=seconds;invalidate();}
        private int size=0,head=0;
        private long frozenAt=0;
        void freeze(){frozenAt=android.os.SystemClock.elapsedRealtime();revision++;invalidate();}
        void setCompact(boolean enabled){compact=enabled;invalidate();}
        // Both charts are UI-thread-owned. Mirror data only when samples/reset/freeze change.
        void syncFrom(RateChart source){
            if(mirroredRevision!=source.revision){
                System.arraycopy(source.data,0,data,0,data.length);System.arraycopy(source.times,0,times,0,times.length);
                size=source.size;head=source.head;frozenAt=source.frozenAt;nativeMode=source.nativeMode;mirroredRevision=source.revision;
            }
            invalidate();
        }
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Typeface chartFont=Typeface.create("sans-serif-condensed",Typeface.NORMAL);
        private final Path line=new Path(),area=new Path();
        RateChart(Context c){super(c);setNativeMode(false);}
        void setNativeMode(boolean mode){nativeMode=mode;revision++;setContentDescription(mode?"最近60秒，按实际RPC完成时间采样，目标500毫秒":"最近60秒算力采样");invalidate();}
        void reset(){size=head=0;frozenAt=0;revision++;invalidate();}
        void add(double x,long at){if(!Double.isFinite(x)||x<0||at<=0)return;
            if(size>0&&at<=times[(head+data.length-1)%data.length])return;
            data[head]=x;times[head]=at;head=(head+1)%data.length;size=Math.min(size+1,data.length);revision++;invalidate();}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            float left=dp(getContext(),4),right=getWidth()-dp(getContext(),45),top=dp(getContext(),24),bottom=getHeight()-dp(getContext(),23);
            if(right<=left||bottom<=top)return;
            int ink=color(this,com.google.android.material.R.attr.colorOnSurface,0xffeeeeee),accent=color(this,androidx.appcompat.R.attr.colorPrimary,0xff79d5bf);
            p.setStyle(Paint.Style.FILL);p.setTypeface(chartFont);p.setColor(ink);p.setAlpha(180);p.setTextSize(dp(getContext(),11));
            c.drawText("最近 "+(windowSeconds==60?"60 秒":windowSeconds/60+" 分钟"),left,dp(getContext(),13),p);
            long now=frozenAt>0?frozenAt:android.os.SystemClock.elapsedRealtime();
            while(size>0&&times[(head-size+data.length)%data.length]<now-900000)size--;
            double max=0;int visible=0;
            for(int i=0;i<size;i++){int k=(head-size+i+data.length)%data.length;if(times[k]>=now-windowSeconds*1000L){visible++;max=Math.max(max,data[k]);}}
            if(visible==0){
                if(compact){
                    p.setTextAlign(Paint.Align.CENTER);p.setTextSize(dp(getContext(),12));p.setAlpha(150);
                    c.drawText("暂无吞吐采样",getWidth()/2f,(top+bottom)/2f,p);
                    p.setTextAlign(Paint.Align.LEFT);p.setAlpha(255);return;
                }
                // Center the two-line block inside the FULL chart width, not the axis-reserved plot.
                float centerX=getWidth()/2f,centerY=(top+getHeight()-dp(getContext(),4))/2f;
                p.setTextAlign(Paint.Align.CENTER);p.setTextSize(dp(getContext(),14));Paint.FontMetrics first=p.getFontMetrics();
                float firstH=first.descent-first.ascent,gap=dp(getContext(),7);
                p.setTextSize(dp(getContext(),12));Paint.FontMetrics second=p.getFontMetrics();
                float secondH=second.descent-second.ascent,blockTop=centerY-(firstH+gap+secondH)/2f;
                p.setAlpha(190);p.setTextSize(dp(getContext(),14));c.drawText("暂无吞吐采样",centerX,blockTop-first.ascent,p);
                p.setAlpha(140);p.setTextSize(dp(getContext(),12));c.drawText("开始计算后显示实时趋势",centerX,blockTop+firstH+gap-second.ascent,p);
                p.setTextAlign(Paint.Align.LEFT);p.setAlpha(255);return;
            }
            double ymax=RateFormat.chartCeiling(max);
            // Reserve measured width for all axis labels (including fractional M).
            float axisWidth=0;
            for(int i=0;i<=3;i++)axisWidth=Math.max(axisWidth,p.measureText(RateFormat.axis(ymax*i/3)));
            right=getWidth()-axisWidth-dp(getContext(),8);
            if(right<=left)return;
            for(int i=0;i<=3;i++){
                float y=bottom-(bottom-top)*i/3f;
                p.setColor(ink);p.setAlpha(35);p.setStrokeWidth(dp(getContext(),1));c.drawLine(left,y,right,y,p);
                p.setAlpha(180);c.drawText(RateFormat.axis(ymax*i/3),right+dp(getContext(),4),y+dp(getContext(),3),p);
            }
            if(size>0){
                line.reset();area.reset();long last=0;int count=0;float prevX=0;
                for(int i=0;i<size;i++){
                    int k=(head-size+i+data.length)%data.length;
                    if(times[k]<now-windowSeconds*1000L)continue;
                    float x=right-(right-left)*Math.max(0,now-times[k])/(windowSeconds*1000f);
                    float y=bottom-(bottom-top)*(float)(data[k]/ymax);
                    if(count==0||times[k]-last>1800){
                        if(count>0){area.lineTo(prevX,bottom);area.close();}
                        line.moveTo(x,y);area.moveTo(x,bottom);area.lineTo(x,y);
                    }else{line.lineTo(x,y);area.lineTo(x,y);}
                    prevX=x;last=times[k];count++;
                }
                if(count>0){area.lineTo(prevX,bottom);area.close();p.setStyle(Paint.Style.FILL);p.setAlpha(255);p.setShader(new LinearGradient(0,top,0,bottom,0x3896e1ce,0x0096e1ce,Shader.TileMode.CLAMP));c.drawPath(area,p);p.setShader(null);}
                p.setColor(accent);p.setAlpha(255);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(getContext(),2));p.setStrokeJoin(Paint.Join.ROUND);c.drawPath(line,p);p.setStyle(Paint.Style.FILL);
                for(int i=0;i<size;i++){
                    int k=(head-size+i+data.length)%data.length;
                    if(times[k]>=now-windowSeconds*1000L&&(i==0||times[k]-times[(k+data.length-1)%data.length]>1800))c.drawCircle(right-(right-left)*Math.max(0,now-times[k])/(windowSeconds*1000f),bottom-(bottom-top)*(float)(data[k]/ymax),dp(getContext(),2),p);
                }
            }
            p.setColor(ink);p.setAlpha(160);c.drawText(windowSeconds==60?"-60s":"-"+windowSeconds/60+"m",left,getHeight()-dp(getContext(),5),p);c.drawText(frozenAt>0?"停止时": "现在",right-dp(getContext(),36),getHeight()-dp(getContext(),5),p);p.setAlpha(255);
        }
    }
    static final class SensorGrid extends LinearLayout {
        private final Tile[] tiles=new Tile[10];
        private final TextView status,more;
        private final LinearLayout grid,unreadableGrid;
        private boolean expanded=false;
        private int availableMask=-1;
        private android.animation.ValueAnimator expansion;
        private static final android.view.animation.Interpolator SENSOR_MOTION=new android.view.animation.PathInterpolator(.2f,0f,0f,1f);
        SensorGrid(Context c){super(c);setOrientation(VERTICAL);
            String[] names={"HVX","HMX","CPU","GPU","电池","NPU","SoC","外壳","电池净功率","内存"};
            grid=new LinearLayout(c);grid.setOrientation(VERTICAL);addView(grid,new LayoutParams(-1,-2));
            for(int i=0;i<tiles.length;i++)tiles[i]=new Tile(c,names[i]);
            status=new TextView(c);status.setTextSize(12);status.setTypeface(Typeface.create("sans-serif-condensed",Typeface.NORMAL));status.setTextColor(color(this,com.google.android.material.R.attr.colorOnSurfaceVariant,0xffbbbbbb));
            LayoutParams lp=new LayoutParams(-1,-2);lp.topMargin=dp(c,4);addView(status,lp);
            more=new TextView(c);more.setTextSize(13);more.setTypeface(Typeface.create("sans-serif-condensed",Typeface.NORMAL));more.setTextColor(0xff96e1ce);more.setGravity(android.view.Gravity.CENTER_VERTICAL);more.setMinHeight(dp(c,48));more.setOnClickListener(v->toggleUnavailable());addView(more,new LayoutParams(-1,-2));
            unreadableGrid=new LinearLayout(c);unreadableGrid.setOrientation(VERTICAL);unreadableGrid.setClipChildren(true);unreadableGrid.setClipToPadding(true);
            addView(unreadableGrid,new LayoutParams(-1,0));unreadableGrid.setVisibility(View.GONE);rebuild(0);
        }
        private void updateToggle(){
            int missing=8-Integer.bitCount(availableMask&255);
            more.setVisibility(missing==0?View.GONE:View.VISIBLE);
            more.setText(expanded?"收起不可读传感器  ∧":"其他传感器 · "+missing+" 项不可读  ∨");
        }
        private void stopExpansion(){
            if(expansion!=null){android.animation.ValueAnimator old=expansion;expansion=null;old.cancel();}
        }
        private void settleExpansion(){
            unreadableGrid.getLayoutParams().height=expanded?LayoutParams.WRAP_CONTENT:0;
            unreadableGrid.setAlpha(1f);
            unreadableGrid.setVisibility(expanded?View.VISIBLE:View.GONE);
            unreadableGrid.requestLayout();
            unreadableGrid.setImportantForAccessibility(expanded?View.IMPORTANT_FOR_ACCESSIBILITY_AUTO:View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        }
        private void toggleUnavailable(){
            if((availableMask&255)==255)return;
            int width=getWidth()-getPaddingLeft()-getPaddingRight();
            int from=unreadableGrid.getVisibility()==View.VISIBLE?unreadableGrid.getHeight():0;
            float fromAlpha=unreadableGrid.getVisibility()==View.VISIBLE?unreadableGrid.getAlpha():0f;
            stopExpansion();expanded=!expanded;updateToggle();
            if(width<=0||!android.animation.ValueAnimator.areAnimatorsEnabled()||!isShown()){settleExpansion();return;}
            unreadableGrid.setVisibility(View.VISIBLE);
            unreadableGrid.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            unreadableGrid.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
            int to=expanded?unreadableGrid.getMeasuredHeight():0;
            final float toAlpha=expanded?1f:0f;
            if(from==to){settleExpansion();return;}
            unreadableGrid.getLayoutParams().height=from;unreadableGrid.setAlpha(fromAlpha);unreadableGrid.requestLayout();
            android.animation.ValueAnimator animator=android.animation.ValueAnimator.ofFloat(0f,1f);expansion=animator;
            animator.setDuration(expanded?300:240);animator.setInterpolator(SENSOR_MOTION);
            animator.addUpdateListener(a->{if(expansion!=animator)return;float t=(Float)a.getAnimatedValue();
                unreadableGrid.getLayoutParams().height=Math.round(from+(to-from)*t);
                unreadableGrid.setAlpha(fromAlpha+(toAlpha-fromAlpha)*t);unreadableGrid.requestLayout();});
            animator.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){if(expansion==animator){expansion=null;settleExpansion();}}});
            animator.start();
        }
        private void populate(LinearLayout target,int mask,boolean unavailable){
            LinearLayout row=null;int count=0;int[] order={0,1,5,2,3,4,6,7,8,9};
            for(int i:order){
                boolean missing=i<8&&(mask&(1<<i))==0;
                if(missing!=unavailable)continue;
                if(count%2==0){row=new LinearLayout(getContext());row.setOrientation(HORIZONTAL);LayoutParams lp=new LayoutParams(-1,-2);lp.topMargin=dp(getContext(),7);target.addView(row,lp);}
                LayoutParams lp=new LayoutParams(0,-2,1);if(count%2==1)lp.setMarginStart(dp(getContext(),8));row.addView(tiles[i],lp);count++;
            }
            if(count%2!=0&&row!=null)row.addView(new View(getContext()),new LayoutParams(0,1,1));
        }
        private void rebuild(int mask){
            stopExpansion();availableMask=mask;
            for(Tile tile:tiles){android.view.ViewParent parent=tile.getParent();if(parent instanceof LinearLayout)((LinearLayout)parent).removeView(tile);}
            grid.removeAllViews();unreadableGrid.removeAllViews();
            populate(grid,mask,false);populate(unreadableGrid,mask,true);
            if((mask&255)==255)expanded=false;
            updateToggle();settleExpansion();
        }
        @Override protected void onDetachedFromWindow(){stopExpansion();settleExpansion();super.onDetachedFromWindow();}
        void update(ThermalMonitor.Sample s){
            double[] t={s.hvx.value,s.hmx.value,s.cpu.value,s.gpu.value,s.battery,s.nsp.value,s.soc.value,s.skin.value};
            int mask=0;for(int i=0;i<t.length;i++)if(Double.isFinite(t[i]))mask|=1<<i;if(mask!=availableMask)rebuild(mask);
            for(int i=0;i<t.length;i++)tiles[i].set(t[i],"°C",i==4?45:100,i==4?40:85,i==4?45:95);
            tiles[8].set(Double.isFinite(s.power)?Math.abs(s.power):Double.NaN,"W",15,Double.POSITIVE_INFINITY,Double.POSITIVE_INFINITY);
            tiles[9].set(s.memUse,"%",100,80,95);
            String[] thermal={"正常","轻度","中度","严重","临界","紧急","关机"};
            String th=s.thermal>=0&&s.thermal<thermal.length?thermal[s.thermal]:"未知";
            status.setText("系统热状态："+th+"  ·  "+s.readable+" 个温区  ·  "+(s.powerKind.equals("charging")?"充电":s.powerKind.equals("discharging")?"放电":"电池")+"  "+(s.powerSource.equals("bm_ma_assumed")?"净功率未校准":"净功率估算")+"  ·  CPU "+(Double.isFinite(s.cpuUse)?String.format(Locale.US,"%.0f%%",s.cpuUse):"N/A"));
        }
    }
    private static final class Tile extends LinearLayout {
        private final TextView value;
        private final Meter meter;
        Tile(Context c,String label){super(c);setOrientation(VERTICAL);setPadding(dp(c,12),dp(c,10),dp(c,12),dp(c,10));
            GradientDrawable bg=new GradientDrawable();bg.setColor(0xff253140);bg.setCornerRadius(dp(c,12));setBackground(bg);
            TextView title=new TextView(c);title.setText(label);title.setTextSize(11);title.setTypeface(Typeface.create("sans-serif-condensed",Typeface.NORMAL));title.setTextColor(color(this,com.google.android.material.R.attr.colorOnSurfaceVariant,0xffbbbbbb));addView(title);
            value=new TextView(c);value.setText("—");value.setTextSize(22);value.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));value.setFontFeatureSettings("tnum");addView(value);
            meter=new Meter(c);LayoutParams lp=new LayoutParams(-1,dp(c,4));lp.topMargin=dp(c,5);addView(meter,lp);
        }
        void set(double v,String unit,double max,double warn,double hot){
            int ink=color(this,com.google.android.material.R.attr.colorOnSurface,0xffeeeeee),accent=color(this,androidx.appcompat.R.attr.colorPrimary,0xff79d5bf);
            int tone=v>=hot?0xffef7878:v>=warn?0xffdca858:accent;
            value.setText(Double.isFinite(v)?String.format(Locale.US,"%.1f %s",v,unit):"—");
            value.setTextColor(Double.isFinite(v)&&v>=warn?tone:ink);meter.set(Double.isFinite(v)?Math.max(0,Math.min(1,v/max)):0,tone);
        }
    }
    private static final class Meter extends View {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);float fraction;int tint;
        Meter(Context c){super(c);}
        void set(double f,int c){fraction=(float)f;tint=c;invalidate();}
        @Override protected void onDraw(Canvas c){float h=getHeight(),w=getWidth();p.setColor(tint);p.setAlpha(35);c.drawRoundRect(0,0,w,h,h/2,h/2,p);p.setAlpha(255);if(fraction>0)c.drawRoundRect(0,0,w*fraction,h,h/2,h/2,p);}
    }
}
