package org.cppminer.mobile;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.graphics.Insets;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.EditorInfo;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigationrail.NavigationRailView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import android.view.Gravity;
import android.content.res.ColorStateList;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.color.MaterialColors;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.ComponentName;
import android.content.Context;
import android.os.IBinder;
import android.os.Messenger;
import android.os.Message;
import android.os.RemoteException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicBoolean;
import android.os.BatteryManager;
import android.graphics.Typeface;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private EditText pool, wallet;
    private TextView state, rate, details, hardware, log;
    private DashboardViews.RateChart chart;
    private DashboardViews.SensorGrid sensors;
    private ThermalMonitor thermalMonitor;
    private FloatingActionButton primaryFab,miningActionFab,logActionFab;
    private MaterialButton importAccountButton;
    private boolean applyingAccount=false;
    private static final String ACCOUNT_FORMAT="andromining.pool-account.v1";
    private int fabSwitchEpoch=0;
    private boolean fabSwitching=false,copyMenuClosing=false;
    private final ArrayList<View> copyMenuItems=new ArrayList<>();
    private PayloadManager payloadManager;
    private boolean anchoredConfirmOpen=false;
    private ClipboardRippleButton exportAccountButton;
    private FrameLayout logFrame;
    private View logContent,copyOverlay;
    private androidx.activity.OnBackPressedCallback copyBack;
    private static final Typeface UI_FONT=Typeface.create("sans-serif-condensed",Typeface.NORMAL);
    private static final Typeface UI_BOLD=Typeface.create("sans-serif-condensed",Typeface.BOLD);
    private NavigationRailView rail;
    private LinearLayout sidebar,wideMenu;
    private TextView pageTitle,sideWord;
    private LinearLayout toolbarBrand,logSearchHost;
    private int tabletSearchWidth=320;
    private boolean searchChromeInitialized=false,searchChromeExpanded=false,searchChromeLogPage=false,searchChromeWide=false;
    private boolean tabletPaneAvailable=false,tabletPanePreferred=true,showInlineLogDiagnostics=false;
    private LinearLayout logSupportPane,logControlsHeader,logFilterRow,supportTemperatureRow;
    private FrameLayout logSupportSlot;
    private ScrollView logSupportScroll;
    private int logSupportWidth=0;
    private android.animation.ValueAnimator logPaneMotion;
    private boolean logPaneAnimating=false;
    private TextView supportMemory;
    private com.google.android.material.progressindicator.LinearProgressIndicator supportMemoryBar;
    private View supportHvxTile,supportHmxTile,supportFallbackTile;
    private TextView supportFallback,supportFallbackLabel;
    private boolean tabletSingleLogBar=false;
    private LinearLayout logInlineTools;
    private MaterialButton tabletPaneToggle;
    private DashboardViews.RateChart logSupportChart;
    private TextView supportPayload,supportRate,supportPool,supportHvx,supportHmx,supportPower,supportPowerNote,supportPass,supportSummary,supportIssues;
    private ThermalMonitor.Sample latestThermalSample;
    private EditText logSearch;
    private ImageButton logSearchClear;
    private final MaterialButton[] sideItems=new MaterialButton[3];
    private boolean expandedNav=false;
    private boolean wideNav=false, editingIme=false;
    private int pageId=1, logMode=0;
    private TextView avgMetric,peakMetric,sharesMetric,eventsView,sessionPool,sessionBackend,sessionVersion,logSummary,toolbarStatus,effMetric;
    private double sessionPeak=Double.NaN,lastLive=Double.NaN,lastPower=Double.NaN;
    private final ArrayList<MaterialButton> logFilters=new ArrayList<>();
    private static final int NAV_SURFACE=0xff1a2330;
    private FrameLayout insetRoot;
    private FrameLayout floatingNavHost;
    private LinearLayout homeContent,settingsContent,logPageContent,topBar;
    private int pageContentPad=16,fabMargin=16,systemTop=0;
    private static final int FLOAT_NAV_HEIGHT=56,FLOAT_NAV_BOTTOM=6,FLOAT_NAV_CLEARANCE=68;
    private static final int ACTION_SIZE=56,ACTION_GAP=8;
    private boolean sideBySide=true;
    private int floatingNavWidth=0;
    private int floatingNavClearance(){return !wideNav&&!editingIme?dp(FLOAT_NAV_CLEARANCE):0;}
    private int bottomSystemClearance(){return Math.max(0,systemBottom-(editingIme?imeBottom:0));}
    private int bottomOverlayClearance(){return bottomSystemClearance()+floatingNavClearance();}
    private int fabBottomMargin(){return !wideNav&&sideBySide?bottomSystemClearance()+dp(FLOAT_NAV_BOTTOM):bottomOverlayClearance()+dp(fabMargin);}
    private int phoneFabCenterOffset(){return (floatingNavWidth+dp(ACTION_GAP))/2;}
    private int logPageBottom(){return wideNav?dp(fabMargin)+bottomSystemClearance():bottomOverlayClearance()+dp(4);}
    private boolean deletingPayloads=false;
    private int systemBottom=0,imeBottom=0;
    private com.google.android.material.button.MaterialButtonToggleGroup logModeGroup;
    private long lastOverviewRevision=-1,lastOverviewUi=0;
    private long sessionPasses=0,sessionSummaries=0,sessionIssues=0;
    private final java.util.ArrayDeque<String> eventRaw=new java.util.ArrayDeque<>();
    private final java.util.ArrayDeque<String> eventLabels=new java.util.ArrayDeque<>();
    private TextView rateCaption,passCount,summaryCount,issueCount;
    private static final Pattern NULL_ERROR=Pattern.compile("\"error\"\\s*:\\s*null");
    private static final Pattern ZERO_ERRORS=Pattern.compile("(?:errors?|mismatch)=0\\b");
    private static final Pattern ISSUE_WORD=Pattern.compile("\\b(?:warn(?:ing)?|error|failed|fail|watchdog|exception|timeout)\\b");
    private boolean poolConnected=false;
    private String logQuery="";
    private TextView payloadLabel,engine;
    private Button importPayload,selectPayload;
    private com.google.android.material.materialswitch.MaterialSwitch extremeSwitch,debugSwitch;
    private AutoLabBridge bridge;
    private AutoLabService labService;
    private boolean labBound=false,labStarting=false;
    private final ServiceConnection labConnection=new ServiceConnection(){
        @Override public void onServiceConnected(ComponentName n,IBinder binder){
            labService=((AutoLabService.LocalBinder)binder).service();
            if(!labStarting||isDestroyed()){disableLab();return;}
            try{labService.enable(bridge,()->{if(running&&bridgeTask!=null)halt("通知栏手动停止");else if(!bridge.busy()&&!running)disableLab();},()->{if(running&&bridgeTask!=null)halt("调试服务已停止");if(!isDestroyed()){setDebugChecked(false);refreshBridgeUi();}});setDebugChecked(true);}
            catch(Exception e){disableLab();Toast.makeText(MainActivity.this,"调试服务启动失败："+e.getMessage(),Toast.LENGTH_LONG).show();}
            finally{labStarting=false;refreshBridgeUi();}
        }
        @Override public void onServiceDisconnected(ComponentName n){labService=null;labStarting=false;if(running&&bridgeTask!=null)halt("调试服务断开");setDebugChecked(false);refreshBridgeUi();}
    };
    private TextView debugStatus;
    private ClipboardRippleButton debugPair;
    private String bridgeTask;
    private boolean changingDebug=false,bridgeUnsafe=false;
    private volatile boolean bridgeWriterSafe=true;
    private volatile String bridgeStopReason="";
    private boolean extremeMode=false,changingExtreme=false;
    private volatile boolean runExtreme=false;
    private volatile String extremeToken="";
    private volatile PayloadStore.Payload chosen;
    private final AtomicBoolean engineBusy=new AtomicBoolean(false),importBusy=new AtomicBoolean(false);
    private static final int IMPORT_PAYLOAD_REQUEST=6001;
    
    private ScrollView logScroll;
    private boolean followLog=true,logFingerDown=false,logTailLayoutPending=false;
    private int logTailGeneration=0;
    private final Object logLock=new Object();
    private volatile File logSession;
    private File pendingExportSession;
    private static final int EXPORT_LOG_REQUEST=5200;
    private final AtomicBoolean exportBusy=new AtomicBoolean(false);
    private final StringBuilder logTail=new StringBuilder(), summaryTail=new StringBuilder(), displayTail=new StringBuilder();
    private static final int LOG_LIMIT=262144, SUMMARY_LIMIT=131072, DISPLAY_LIMIT=16384;
    private long logRevision=0, shownRevision=-1;
    // All render state is UI-thread-owned. At most one background render in flight.
    private boolean logRenderBusy=false,logRenderPending=false;
    private int logRenderEpoch=0;
    private String renderedRaw=null,renderedQuery="";
    private int renderedMode=-1;
    private android.text.PrecomputedText.Params renderedMetrics;
    private String lastBench="";
    private final AtomicBoolean statsBusy=new AtomicBoolean(false);
    private volatile boolean nativeRateExpected=false;
    private long rateEpoch=-1,rateSeq=0,rateOffsetMs=0,lastRateReceived=0;
    private double nativeRateSpan=0,nativeRateGapMs=0;
    private void acceptRate(int run,long epoch,String message){
        RateSample sample=RateSample.parse(message);
        if(sample==null)return;
        try{
            final long seq=sample.seq,end=sample.endUs/1000L;
            final double interval=sample.intervalMs,live=sample.macPerSecond;
            final long received=android.os.SystemClock.elapsedRealtime();
            ui.post(()->{
                if(!current(run)||epoch!=attemptId||!nativeRateExpected||!monitorVisible)return;
                if(rateEpoch!=epoch){rateEpoch=epoch;rateSeq=0;rateOffsetMs=received-end;chart.reset();}
                if(seq<=rateSeq)return;
                nativeRateGapMs=lastRateReceived==0?0:received-lastRateReceived;
                rateSeq=seq;nativeRateSpan=interval;lastRateReceived=received;
                chart.add(live,Math.min(received,rateOffsetMs+end));
                rate.setText(fmt(live));recordLive(live);
            });
        }catch(RuntimeException ignored){}
    }
    private final AtomicBoolean monitorBusy=new AtomicBoolean(false);
    private boolean monitorVisible=false;
    private int monitorEpoch=0;
    private long lastSensorLog=0;
    private final Runnable monitorTick=new Runnable(){
        @Override public void run(){
            if(!monitorVisible&&!labBackground())return;
            final int epoch=monitorEpoch;
            if(monitorBusy.compareAndSet(false,true)){
                new Thread(()->{
                    try{
                        ThermalMonitor.Sample sample=thermalMonitor.sample();
                        ui.post(()->{
                            if((!monitorVisible&&!labBackground())||epoch!=monitorEpoch)return;
                            latestThermalSample=sample;if(monitorVisible)sensors.update(sample);lastPower="discharging".equals(sample.powerKind)?Math.abs(sample.power):Double.NaN;refreshOverview();
                            
                            if(sample.time-lastSensorLog>=2000){
                                lastSensorLog=sample.time;
                                synchronized(logLock){
                                    String line=sample.logLine()+" mining="+(running?1:0);
                                    if(running&&!runExtreme)writeLogEvent(logSession,line);
                                    addBounded(logTail,line,LOG_LIMIT);
                                    addBounded(summaryTail,line,SUMMARY_LIMIT);
                                    indexLogLocked(line);
                                    ++logRevision;
                                }
                                if(!running)refreshLog(false);
                            }
                        });
                    }finally{monitorBusy.set(false);}
                },"device-monitor").start();
            }
            ui.postDelayed(this,1000);
        }
    };
    private final Runnable logRefresh=new Runnable(){
        @Override public void run(){
            refreshLog(false);
            if(running)ui.postDelayed(this,1000);
        }
    };
    private boolean diagnostic=false;
    private BottomNavigationView navigation;

    private volatile String backend = "";
    private volatile long attemptId = 0;
    private volatile Process process;
    private volatile int generation = 0;
    private volatile int port;
    private volatile boolean running = false;
    private int threads;
    private final Runnable ticker = new Runnable() {
        public void run() {
            if (!running) return;
            PowerManager pm = getSystemService(PowerManager.class);
            Intent b = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int temp = b == null ? -1 : b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
            if ((Build.VERSION.SDK_INT >= 29 && pm != null && pm.getCurrentThermalStatus() >= PowerManager.THERMAL_STATUS_SEVERE) || temp >= 450) {
                halt("过热保护：已停止"); return;
            }
            if(nativeRateExpected){
                chart.invalidate();
                if(lastRateReceived==0||android.os.SystemClock.elapsedRealtime()-lastRateReceived>Math.max(1600,2.5*nativeRateSpan))rate.setText("—");
            }
            if(backend.isEmpty()) details.setText("检测硬件 · 电池温度："+(temp<0?"—":String.format(Locale.US,"%.1f °C",temp/10.0)));
            final int run = generation;
            final int apiPort = port;
            if(!diagnostic && statsBusy.compareAndSet(false,true))
                new Thread(() -> {
                    try{
                        poll(run,apiPort,temp);
                    }finally{statsBusy.set(false);}
                }, "miner-stats").start();
            ui.postDelayed(this, 500);
        }
    };
    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }
    private TextView text(String s, int size) { TextView t = new TextView(this); t.setTypeface(UI_FONT);t.setText(s); t.setTextSize(size); t.setTextColor(MaterialColors.getColor(t,com.google.android.material.R.attr.colorOnSurface,0xffeeeeee)); return t; }
    private void add(LinearLayout l, View v, int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2); p.topMargin=dp(top); l.addView(v,p); }
    private LinearLayout vertical(int padding) {
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(padding),dp(padding),dp(padding),dp(padding));return l;
    }
    private TextView heading(String label) {
        TextView t=text(label,18);t.setTypeface(Typeface.create(UI_FONT,500,false));return t;
    }
    private LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private ImageView brandLogo(int size){
        ImageView image=new ImageView(this);image.setImageResource(R.drawable.ic_andromining_mark);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setLayoutParams(new LinearLayout.LayoutParams(dp(size),dp(size)));
        image.setContentDescription("Andromining");return image;
    }
    private void separator(LinearLayout parent,int margin){
        View line=new View(this);line.setBackgroundColor(0xff303d4c);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(1));p.topMargin=dp(margin);p.bottomMargin=dp(margin);parent.addView(line,p);
    }
    private void trailing(LinearLayout parent,View child,int space){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.setMarginStart(dp(space));parent.addView(child,p);
    }
    private void changePageHeading(int id){
        if(pageTitle!=null)pageTitle.setText(id==1?"概览":id==2?"配置":"日志");
        syncLogSearchChrome();
        for(int i=0;i<sideItems.length;i++){MaterialButton item=sideItems[i];if(item==null)continue;boolean checked=i+1==id;item.setSelected(checked);item.setBackgroundTintList(ColorStateList.valueOf(checked?0xff284b46:0xff17212d));item.setTextColor(checked?0xffb4f0df:0xffa6b4c4);item.setIconTint(ColorStateList.valueOf(checked?0xffb4f0df:0xffa6b4c4));}
    }
    // Keep search in the same app-bar row. On focus the field takes the full row;
    // the query and log mode persist when the user switches destinations.
    private void syncLogSearchChrome(){
        if(toolbarBrand==null||logSearchHost==null||logSearch==null||toolbarStatus==null)return;
        boolean logPage=pageId==3,expanded=logPage&&!wideNav&&logSearch.hasFocus();
        boolean animateSearch=searchChromeInitialized&&logPage&&searchChromeLogPage&&!wideNav&&!searchChromeWide&&expanded!=searchChromeExpanded&&motionEnabled()&&topBar!=null&&topBar.isLaidOut();
        if(animateSearch){
            android.transition.TransitionSet transition=new android.transition.TransitionSet();
            transition.setOrdering(android.transition.TransitionSet.ORDERING_TOGETHER);
            android.transition.ChangeBounds bounds=new android.transition.ChangeBounds();bounds.addTarget(logSearchHost);bounds.setDuration(280);bounds.setInterpolator(MOTION_STANDARD);transition.addTransition(bounds);
            android.transition.Fade fade=new android.transition.Fade();fade.addTarget(toolbarBrand);fade.addTarget(toolbarStatus);fade.addTarget(logSearchClear);fade.setDuration(180);transition.addTransition(fade);
            android.transition.TransitionManager.beginDelayedTransition(topBar,transition);
        }
        searchChromeInitialized=true;searchChromeExpanded=expanded;searchChromeLogPage=logPage;searchChromeWide=wideNav;
        logSearchHost.setVisibility(logPage?View.VISIBLE:View.GONE);
        toolbarBrand.setVisibility(expanded?View.GONE:View.VISIBLE);
        toolbarStatus.setVisibility(expanded?View.GONE:View.VISIBLE);
        LinearLayout.LayoutParams bp=(LinearLayout.LayoutParams)toolbarBrand.getLayoutParams();
        boolean integrated=logPage&&tabletSingleLogBar;
        int w=logPage&&(!wideNav||integrated)?-2:0;float weight=logPage&&(!wideNav||integrated)?0f:1f;
        if(bp.width!=w||bp.weight!=weight){bp.width=w;bp.weight=weight;toolbarBrand.setLayoutParams(bp);}
        LinearLayout.LayoutParams sp=(LinearLayout.LayoutParams)logSearchHost.getLayoutParams();
        int gap=logPage&&!expanded?dp(8):0;
        int sw=logPage&&wideNav&&!integrated?dp(tabletSearchWidth):0;float searchWeight=logPage&&wideNav&&!integrated?0f:1f;
        if(sp.width!=sw||sp.weight!=searchWeight||sp.getMarginStart()!=gap||sp.getMarginEnd()!=gap){sp.width=sw;sp.weight=searchWeight;sp.setMarginStart(gap);sp.setMarginEnd(gap);logSearchHost.setLayoutParams(sp);}
        logSearchClear.setVisibility(logPage&&(logSearch.hasFocus()||logSearch.length()>0)?View.VISIBLE:View.GONE);
        syncTabletLogChrome();
        updateToolbarStatus();
    }
    private void updateToolbarStatus(){
        if(toolbarStatus==null)return;
        String status=running?(poolConnected?(pageId==3?"● 已连接":"●  矿池已连接"):"●  运行中"):"○  未运行";
        if(!status.contentEquals(toolbarStatus.getText()))toolbarStatus.setText(status);
        toolbarStatus.setTextColor(running?0xff96e1ce:0xffaab8ca);
        toolbarStatus.setContentDescription(running?(poolConnected?"矿池已连接":"运行中"):"未运行");
    }
    private void showAppVersion(){
        String version="";try{version=getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception ignored){}
        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Andromining").setMessage("Universal · "+version).setPositiveButton("关闭",null).show();
    }
    private void setupWideMenu(){
        String[] names={"概览","配置","日志"};int[] icons={R.drawable.ic_dashboard,R.drawable.ic_settings,R.drawable.ic_log};
        for(int i=0;i<3;i++){
            final int id=i+1;MaterialButton item=action(names[i],true);item.setStrokeWidth(0);item.setIconResource(icons[i]);item.setIconSize(dp(22));item.setIconGravity(MaterialButton.ICON_GRAVITY_START);item.setIconPadding(dp(14));item.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);item.setPaddingRelative(dp(16),0,dp(12),0);item.setCornerRadius(dp(14));item.setTextSize(14);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(52));lp.bottomMargin=dp(6);wideMenu.addView(item,lp);sideItems[i]=item;item.setOnClickListener(v->rail.setSelectedItemId(id));
        }
        changePageHeading(pageId);
    }
    private void detach(View view){android.view.ViewParent p=view.getParent();if(p instanceof android.view.ViewGroup)((android.view.ViewGroup)p).removeView(view);}
    // Each tablet column owns its own vertical flow. A sensor expansion
    // must not impose MATCH_PARENT height on the rate card or move the
    // events card in the opposite column.
    private void layoutOverview(LinearLayout home,LinearLayout left,LinearLayout right,
            View rateCard,View deviceCard,View eventsCard,View sessionCard,boolean expanded){
        boolean alreadyWide=left.getParent()==home&&right.getParent()==home&&home.getOrientation()==LinearLayout.HORIZONTAL
            &&rateCard.getParent()==left&&eventsCard.getParent()==left&&deviceCard.getParent()==right&&sessionCard.getParent()==right;
        boolean alreadyNarrow=home.getOrientation()==LinearLayout.VERTICAL&&rateCard.getParent()==home
            &&deviceCard.getParent()==home&&eventsCard.getParent()==home&&sessionCard.getParent()==home;
        if(expanded?alreadyWide:alreadyNarrow)return;
        for(View card:new View[]{rateCard,deviceCard,eventsCard,sessionCard})detach(card);
        home.removeAllViews();
        home.setBaselineAligned(false);home.setGravity(Gravity.TOP);
        if(expanded){
            home.setOrientation(LinearLayout.HORIZONTAL);
            // Independent WRAP_CONTENT columns preserve the existing 3:2
            // width ratio without sharing a row's measured height.
            home.addView(left,new LinearLayout.LayoutParams(0,-2,3));
            LinearLayout.LayoutParams rightP=new LinearLayout.LayoutParams(0,-2,2);
            rightP.setMarginStart(dp(16));home.addView(right,rightP);
            add(left,rateCard,0);add(left,eventsCard,16);
            add(right,deviceCard,0);add(right,sessionCard,16);
        }else{
            // Preserve the original phone/split-screen reading order.
            home.setOrientation(LinearLayout.VERTICAL);
            add(home,rateCard,0);add(home,deviceCard,16);
            add(home,eventsCard,16);add(home,sessionCard,16);
        }
    }
    private void setRowGap(View view,int gap){
        android.view.ViewGroup.LayoutParams raw=view.getLayoutParams();
        if(raw instanceof LinearLayout.LayoutParams){LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)raw;lp.topMargin=dp(gap);view.setLayoutParams(lp);}
    }
    private LinearLayout card(LinearLayout page,int top) {
        MaterialCardView c=new MaterialCardView(this);c.setRadius(dp(20));c.setCardElevation(0);
        c.setCardBackgroundColor(MaterialColors.getColor(c,com.google.android.material.R.attr.colorSurfaceContainer,0xff202c3e));
        c.setStrokeWidth(dp(1));c.setStrokeColor(0xff2b3948);LinearLayout content=vertical(20);c.addView(content);add(page,c,top);return content;
    }
    private MaterialButton segment(String label,int tag){
        MaterialButton b=action(label,true);
        b.setId(View.generateViewId());b.setTag(tag);b.setCheckable(true);
        b.setTextSize(12);b.setSingleLine(true);b.setMinWidth(0);b.setMinimumWidth(0);
        b.setPaddingRelative(dp(6),0,dp(6),0);
        b.setCornerRadius(dp(16));
        b.setBackgroundTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{0xff284b46,0xff1a2330}));
        b.setTextColor(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{0xffa9e9d8,0xffa6b4c4}));
        return b;
    }
    private com.google.android.material.button.MaterialButtonToggleGroup segments(){
        com.google.android.material.button.MaterialButtonToggleGroup group=new com.google.android.material.button.MaterialButtonToggleGroup(this);
        group.setSingleSelection(true);group.setSelectionRequired(true);return group;
    }
    private MaterialButton action(String label,boolean outlined) {
        MaterialButton b=new MaterialButton(this,null,outlined?com.google.android.material.R.attr.materialButtonOutlinedStyle:com.google.android.material.R.attr.materialButtonStyle);
        styleAction(b,label,outlined);return b;
    }
    private void styleAction(MaterialButton b,String label,boolean outlined){
        b.setText(label);b.setAllCaps(false);b.setTextSize(13);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setCornerRadius(dp(14));b.setInsetTop(0);b.setInsetBottom(0);b.setPaddingRelative(dp(14),0,dp(14),0);b.setTypeface(Typeface.create(UI_FONT,500,false));
        if(outlined){b.setStrokeColor(ColorStateList.valueOf(0xff405163));b.setTextColor(0xffc8d5e1);}
    }
    private EditText field(LinearLayout l,String label,int type) {
        TextInputLayout box=new TextInputLayout(this,null,com.google.android.material.R.attr.textInputOutlinedStyle);
        box.setHint(label);box.setBoxCornerRadii(dp(12),dp(12),dp(12),dp(12));box.setBoxStrokeColor(0xff708197);TextInputEditText e=new TextInputEditText(box.getContext());e.setSingleLine(true);e.setInputType(type);e.setTextSize(14);e.setTypeface(UI_FONT);
        box.addView(e,new LinearLayout.LayoutParams(-1,-2));add(l,box,12);return e;
    }
    private void hideEditorKeyboard(){
        View focused=getCurrentFocus();
        if(focused!=null){
            InputMethodManager imm=(InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE);
            if(imm!=null)imm.hideSoftInputFromWindow(focused.getWindowToken(),0);
            focused.clearFocus();
        }
    }
    private TextView muted(String label,int size){
        TextView v=text(label,size);v.setTextColor(MaterialColors.getColor(v,com.google.android.material.R.attr.colorOnSurfaceVariant,0xffaab8ca));return v;
    }
    private android.graphics.drawable.GradientDrawable panel(int color,int radius){
        android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(color);bg.setCornerRadius(dp(radius));return bg;
    }
    private TextView metric(LinearLayout row,String label){
        LinearLayout item=vertical(0);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMarginEnd(dp(6));row.addView(item,p);
        add(item,muted(label,12),0);TextView value=text("—",20);value.setTypeface(UI_BOLD);value.setFontFeatureSettings("tnum");add(item,value,4);return value;
    }
    private TextView logCounter(LinearLayout row,String label){
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView caption=muted(label,12);caption.setSingleLine(true);
        row.addView(caption,new LinearLayout.LayoutParams(-2,-2));
        TextView value=text("0",16);value.setTypeface(UI_BOLD);value.setFontFeatureSettings("tnum");value.setSingleLine(true);
        LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(-2,-2);vp.setMarginStart(dp(6));row.addView(value,vp);
        return value;
    }
    private TextView sessionField(LinearLayout row,String label,int startGap){
        LinearLayout col=vertical(0);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMarginStart(dp(startGap));row.addView(col,lp);
        add(col,muted(label,12),0);
        TextView value=text("—",15);value.setTypeface(Typeface.create(UI_FONT,500,false));add(col,value,4);
        return value;
    }
    private String poolHost(){
        if(pool==null)return "未配置";
        String raw=pool.getText().toString().trim();if(raw.isEmpty())return "未配置";
        try{URI u=new URI(raw.contains("://")?raw:"stratum+tcp://"+raw);return u.getHost()==null?"已配置":u.getHost()+(u.getPort()>0?":"+u.getPort():"");}catch(Exception e){return "已配置";}
    }
    private void recordLive(double value){
        if(!Double.isFinite(value)||value<0)return;
        lastLive=value;sessionPeak=Double.isFinite(sessionPeak)?Math.max(sessionPeak,value):value;
        if(peakMetric!=null)peakMetric.setText(fmt(sessionPeak));
    }
    private void resetMetrics(){
        sessionPeak=lastLive=Double.NaN;poolConnected=false;
        if(avgMetric!=null){avgMetric.setText("—");peakMetric.setText("—");sharesMetric.setText("—");effMetric.setText("—");}
    }
    private static boolean isIssue(String line){
        String low=line.toLowerCase(Locale.ROOT);
        low=ZERO_ERRORS.matcher(NULL_ERROR.matcher(low).replaceAll("")).replaceAll("");
        return ISSUE_WORD.matcher(low).find()||line.contains("失败")||line.contains("过热")||line.contains("异常退出");
    }
    // Called once per ingested line, under logLock. No repeated full-buffer scans.
    private void indexLogLocked(String line){
        boolean issue=isIssue(line),pass=line.contains("PASS");
        if(issue)sessionIssues++;
        if(pass)sessionPasses++;
        if(isSummary(line))sessionSummaries++;
        String title=null;
        if(issue)title="⚠  "+(line.length()>80?line.substring(0,77)+"…":line);
        else if(line.contains("POOL_SESSION_READY")||line.equals("矿池已连接"))title="✓  矿池连接成功";
        else if(line.contains("HASH/ELF PASS"))title="✓  载荷完整性校验通过";
        else if(line.contains("HOST_LOAD PASS"))title="✓  原生引擎加载成功";
        else if(pass&&line.contains("FIXED512_GATE"))title="✓  固定算法正确性验证";
        else if(pass&&line.contains("DELTA512_GATE"))title="✓  增量算法正确性验证";
        else if(line.contains("SELECTED"))title="✓  算法路径已选择";
        else if(line.contains("accepted")&&!line.contains("accepted=0"))title="✓  份额相关事件";
        else if(line.startsWith("[APP] STOP"))title="○  "+line.substring(11).trim();
        else if(pass&&line.contains("_GATE"))title="✓  "+line.replace("[SUMMARY] ","").split(" ")[0];
        if(title!=null){if(eventRaw.size()==4){eventRaw.removeFirst();eventLabels.removeFirst();}eventRaw.addLast(line);eventLabels.addLast(title);}
    }
    private void showEventDetails(View anchor){
        String content;
        synchronized(logLock){content=String.join("\n\n",eventRaw);}
        showAnchoredConfirm(anchor,"最近运行事件 · 原始日志",content.isEmpty()?"暂无运行事件":content,null,null,"关闭",null);
    }
    private void refreshOverview(){
        long now=android.os.SystemClock.elapsedRealtime();
        if(now-lastOverviewUi<900)return;lastOverviewUi=now;
        updateToolbarStatus();
        refreshLogSupport();
        if(sessionPool!=null)sessionPool.setText(poolHost());
        if(effMetric!=null)effMetric.setText(running&&Double.isFinite(lastLive)&&Double.isFinite(lastPower)&&lastPower>0.5?fmt(lastLive/lastPower)+"/W":"—");
        long rev,issues,passes,summary;String events;
        synchronized(logLock){rev=logRevision;if(rev==lastOverviewRevision)return;issues=sessionIssues;passes=sessionPasses;summary=sessionSummaries;events=String.join("\n\n",eventLabels);}
        lastOverviewRevision=rev;
        if(eventsView!=null)eventsView.setText(events.isEmpty()?"启动计算后，关键事件将在此显示。":events);
        if(passCount!=null){passCount.setText(Long.toString(passes));summaryCount.setText(Long.toString(summary));issueCount.setText(Long.toString(issues));issueCount.setTextColor(issues>0?0xfff5c681:0xffe2eaf4);}
    }
    private boolean tabletSupportVisible(){
        return wideNav&&tabletPaneAvailable&&tabletPanePreferred&&logSupportPane!=null;
    }
    private void syncTabletLogChrome(){
        if(logControlsHeader==null||logFilterRow==null||tabletPaneToggle==null)return;
        boolean integrated=tabletSingleLogBar,logs=pageId==3;
        logFilterRow.setVisibility(!integrated||logs?View.VISIBLE:View.GONE);
        tabletPaneToggle.setVisibility(wideNav&&tabletPaneAvailable&&(!integrated||logs)?View.VISIBLE:View.GONE);
        logControlsHeader.setVisibility(integrated?View.GONE:View.VISIBLE);
    }
    private void applyTabletLogLayout(){applyTabletLogLayout(false);}
    private void applyTabletLogLayout(boolean animated){
        if(logSupportPane==null||logSupportSlot==null||tabletPaneToggle==null||logInlineTools==null)return;
        boolean show=tabletSupportVisible();
        tabletPaneToggle.setIconResource(show?R.drawable.ic_panel_collapse:R.drawable.ic_panel_expand);
        tabletPaneToggle.setContentDescription(show?"隐藏会话面板，展开日志":"显示会话面板");
        tabletPaneToggle.setTooltipText(show?"隐藏面板":"显示面板");
        logInlineTools.setVisibility(showInlineLogDiagnostics&&!show&&!tabletSingleLogBar?View.VISIBLE:View.GONE);
        syncTabletLogChrome();

        // The clipping slot changes width, not the pane's internal layout.
        // Text/tiles keep their full measured width throughout the reveal.
        FrameLayout.LayoutParams inner=(FrameLayout.LayoutParams)logSupportPane.getLayoutParams();
        int fullWidth=logSupportWidth>0?logSupportWidth:dp(280);
        if(inner.width!=fullWidth){inner.width=fullWidth;logSupportPane.setLayoutParams(inner);}
        LinearLayout.LayoutParams slot=(LinearLayout.LayoutParams)logSupportSlot.getLayoutParams();
        final int from=logSupportSlot.getVisibility()==View.VISIBLE?slot.width:0;
        final int fromGap=logSupportSlot.getVisibility()==View.VISIBLE?slot.getMarginStart():0;
        final float fromAlpha=logSupportSlot.getVisibility()==View.VISIBLE?logSupportPane.getAlpha():0f;
        final int to=show?fullWidth:0,toGap=show?dp(12):0;
        if(logPaneMotion!=null){android.animation.ValueAnimator old=logPaneMotion;logPaneMotion=null;old.cancel();}
        logPaneAnimating=false;
        if(pageId==3&&show)refreshLogSupport();
        if(!animated||pageId!=3||!motionEnabled()||!logSupportSlot.isLaidOut()&&from>0||from==to){
            settleLogPane(show);return;
        }
        // Keep an anchor to the current visible log line when not following
        // the tail. No new log parsing or sensor reads during the resize.
        final android.text.Layout oldLayout=log.getLayout();
        final int anchorOffset;
        final int anchorDelta;
        if(!followLog&&oldLayout!=null){
            int y=Math.max(0,logScroll.getScrollY()-log.getTop()-log.getTotalPaddingTop());
            int line=oldLayout.getLineForVertical(y);
            anchorOffset=oldLayout.getLineStart(line);anchorDelta=y-oldLayout.getLineTop(line);
        }else{anchorOffset=-1;anchorDelta=0;}
        logPaneAnimating=true;
        logSupportPane.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        logSupportPane.setVisibility(View.VISIBLE);logSupportPane.setAlpha(fromAlpha);
        slot.width=from;slot.setMarginStart(fromGap);logSupportSlot.setLayoutParams(slot);logSupportSlot.setVisibility(View.VISIBLE);
        syncNavigationInset();
        android.animation.ValueAnimator animator=android.animation.ValueAnimator.ofFloat(0f,1f);
        logPaneMotion=animator;
        animator.setDuration(show?320:260);
        // Material standard spatial easing for a shared workspace resize.
        animator.setInterpolator(MOTION_STANDARD);
        animator.addUpdateListener(x->{
            if(logPaneMotion!=animator)return;
            float p=(Float)x.getAnimatedValue();
            LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)logSupportSlot.getLayoutParams();
            lp.width=Math.round(from+(to-from)*p);lp.setMarginStart(Math.round(fromGap+(toGap-fromGap)*p));
            logSupportSlot.setLayoutParams(lp);
            logSupportPane.setAlpha(fromAlpha+((show?1f:0f)-fromAlpha)*p);
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(android.animation.Animator x){
                if(logPaneMotion!=animator)return;
                logPaneMotion=null;
                settleLogPane(show);
                if(pageId!=3||isDestroyed())return;
                if(followLog&&!logFingerDown){scrollLatestAfterLayout();refreshLog(false);}
                else if(anchorOffset>=0&&!logFingerDown){
                    logScroll.post(()->{
                        if(pageId!=3||logPaneAnimating||followLog||logFingerDown||log.getLayout()==null)return;
                        android.text.Layout layout=log.getLayout();
                        int line=layout.getLineForOffset(Math.min(anchorOffset,log.length()));
                        logScroll.scrollTo(0,Math.max(0,log.getTop()+log.getTotalPaddingTop()+layout.getLineTop(line)+anchorDelta));
                    });
                }
            }
        });
        animator.start();
    }
    private void settleLogPane(boolean show){
        logPaneAnimating=false;
        int width=logSupportWidth>0?logSupportWidth:dp(280);
        LinearLayout.LayoutParams p=(LinearLayout.LayoutParams)logSupportSlot.getLayoutParams();
        p.width=show?width:0;p.setMarginStart(show?dp(12):0);logSupportSlot.setLayoutParams(p);
        logSupportPane.setAlpha(1f);logSupportPane.setVisibility(show?View.VISIBLE:View.GONE);
        logSupportPane.setImportantForAccessibility(show?View.IMPORTANT_FOR_ACCESSIBILITY_AUTO:View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        logSupportSlot.setVisibility(show?View.VISIBLE:View.GONE);
        syncNavigationInset();
    }
    private void setSupportText(TextView view,CharSequence value){
        if(view!=null&&!android.text.TextUtils.equals(view.getText(),value))view.setText(value);
    }
    private String sensorValue(double value,String unit){
        return Double.isFinite(value)?String.format(Locale.US,"%.1f %s",value,unit):"—";
    }
    private void refreshLogSupport(){
        if(pageId!=3||!tabletSupportVisible()||supportRate==null)return;
        PayloadStore.Payload p=chosen;
        String arch=p==null?"":p.m.optString("dsp_arch","");
        setSupportText(supportPayload,p==null?"未选择载荷":p.coin+" · "+p.backend+(arch.isEmpty()?"":" · "+arch.toUpperCase(Locale.ROOT))+"\n"+p.version);
        setSupportText(supportRate,rate==null?"—":rate.getText());
        setSupportText(supportPool,poolHost());
        ThermalMonitor.Sample sample=latestThermalSample;
        double hvx=sample==null?Double.NaN:sample.hvx.value,hmx=sample==null?Double.NaN:sample.hmx.value;
        boolean hasHvx=Double.isFinite(hvx),hasHmx=Double.isFinite(hmx);
        setSupportText(supportHvx,sensorValue(hvx,"°C"));setSupportText(supportHmx,sensorValue(hmx,"°C"));
        supportHvxTile.setVisibility(hasHvx?View.VISIBLE:View.GONE);supportHmxTile.setVisibility(hasHmx?View.VISIBLE:View.GONE);
        LinearLayout.LayoutParams tempP=(LinearLayout.LayoutParams)supportHmxTile.getLayoutParams();int gap=hasHvx&&hasHmx?dp(8):0;
        if(tempP.getMarginStart()!=gap){tempP.setMarginStart(gap);supportHmxTile.setLayoutParams(tempP);}
        double fallback=Double.NaN;String fallbackName="";
        if(!hasHvx&&!hasHmx&&sample!=null){
            if(Double.isFinite(sample.nsp.value)){fallback=sample.nsp.value;fallbackName="NPU";}
            else if(Double.isFinite(sample.cpu.value)){fallback=sample.cpu.value;fallbackName="CPU";}
            else if(Double.isFinite(sample.gpu.value)){fallback=sample.gpu.value;fallbackName="GPU";}
            else if(Double.isFinite(sample.battery)){fallback=sample.battery;fallbackName="电池温度";}
        }
        boolean hasFallback=Double.isFinite(fallback);
        setSupportText(supportFallbackLabel,fallbackName);setSupportText(supportFallback,sensorValue(fallback,"°C"));
        supportFallbackTile.setVisibility(hasFallback?View.VISIBLE:View.GONE);
        supportTemperatureRow.setVisibility(hasHvx||hasHmx||hasFallback?View.VISIBLE:View.GONE);
        setSupportText(supportPower,sensorValue(sample==null?Double.NaN:Math.abs(sample.power),"W"));
        String powerNote=sample==null||!Double.isFinite(sample.power)?"暂无电池功率数据":
            ("charging".equals(sample.powerKind)?"充电":"discharging".equals(sample.powerKind)?"放电":"电池")+
            ("bm_ma_assumed".equals(sample.powerSource)?" · 估算未校准":" · 净功率估算");
        setSupportText(supportPowerNote,powerNote);
        double memory=sample==null?Double.NaN:sample.memUse;
        boolean memoryAvailable=Double.isFinite(memory)&&memory>=0&&memory<=100;
        setSupportText(supportMemory,memoryAvailable?String.format(Locale.US,"%.1f %%",memory):"—");
        supportMemoryBar.setVisibility(memoryAvailable?View.VISIBLE:View.INVISIBLE);
        if(memoryAvailable)supportMemoryBar.setProgressCompat((int)Math.round(memory),false);
        long passes,summaries,issues;
        synchronized(logLock){passes=sessionPasses;summaries=sessionSummaries;issues=sessionIssues;}
        setSupportText(supportPass,Long.toString(passes));setSupportText(supportSummary,Long.toString(summaries));setSupportText(supportIssues,Long.toString(issues));
        supportIssues.setTextColor(issues>0?0xfff5c681:0xffe2eaf4);
        if(logSupportChart!=null&&chart!=null)logSupportChart.syncFrom(chart);
    }
    private LinearLayout supportTile(LinearLayout row,String label,boolean diagnostic,int gap){
        LinearLayout tile=vertical(10);tile.setBackground(panel(0xff253140,12));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMarginStart(dp(gap));row.addView(tile,lp);
        TextView caption=muted(label,12);caption.setSingleLine(true);caption.setEllipsize(android.text.TextUtils.TruncateAt.END);add(tile,caption,0);
        TextView value=text("—",diagnostic?20:22);value.setTypeface(UI_BOLD);value.setFontFeatureSettings("tnum");value.setSingleLine(true);add(tile,value,3);
        if(diagnostic){caption.setGravity(Gravity.CENTER);value.setGravity(Gravity.CENTER);}
        return tile;
    }
    private TextView tileValue(LinearLayout tile){return (TextView)tile.getChildAt(1);}
    private LinearLayout createLogSupportPane(){
        LinearLayout pane=vertical(0);pane.setBackground(panel(0xff1a2330,16));pane.setClipToOutline(true);
        // Keep the title fixed; the monitoring body scrolls independently.
        LinearLayout titleArea=vertical(0);titleArea.setPadding(dp(16),dp(12),dp(16),dp(8));add(pane,titleArea,0);
        add(titleArea,heading("当前会话"),0);
        supportPayload=muted("未选择载荷",13);supportPayload.setMaxLines(3);supportPayload.setEllipsize(android.text.TextUtils.TruncateAt.END);add(titleArea,supportPayload,4);
        ScrollView scroll=new ScrollView(this);logSupportScroll=scroll;scroll.setFillViewport(false);scroll.setVerticalScrollBarEnabled(true);scroll.setClipToPadding(false);
        scroll.setDescendantFocusability(android.view.ViewGroup.FOCUS_BEFORE_DESCENDANTS);
        pane.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout content=vertical(0);content.setPadding(dp(16),0,dp(16),dp(8));scroll.addView(content,new ScrollView.LayoutParams(-1,-2));
        add(content,muted("算力",12),0);
        supportRate=text("—",30);supportRate.setTypeface(UI_BOLD);supportRate.setTextColor(0xff96e1ce);supportRate.setFontFeatureSettings("tnum");add(content,supportRate,2);
        logSupportChart=new DashboardViews.RateChart(this);logSupportChart.setCompact(true);
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(100));cp.topMargin=dp(2);content.addView(logSupportChart,cp);
        supportPool=muted("未配置",12);supportPool.setMaxLines(2);supportPool.setEllipsize(android.text.TextUtils.TruncateAt.END);add(content,supportPool,2);
        separator(content,8);add(content,heading("设备状态"),0);
        supportTemperatureRow=horizontal();add(content,supportTemperatureRow,6);
        LinearLayout hvx=supportTile(supportTemperatureRow,"HVX",false,0),hmx=supportTile(supportTemperatureRow,"HMX",false,0),fallback=supportTile(supportTemperatureRow,"NPU",false,0);
        supportHvxTile=hvx;supportHmxTile=hmx;supportFallbackTile=fallback;
        supportHvx=tileValue(hvx);supportHmx=tileValue(hmx);supportFallback=tileValue(fallback);supportFallbackLabel=(TextView)fallback.getChildAt(0);
        supportTemperatureRow.setVisibility(View.GONE);
        LinearLayout powerRow=horizontal();add(content,powerRow,6);LinearLayout power=supportTile(powerRow,"电池净功率",false,0);supportPower=tileValue(power);
        supportPowerNote=muted("暂无电池功率数据",11);add(power,supportPowerNote,2);
        LinearLayout memoryRow=horizontal();add(content,memoryRow,6);
        LinearLayout memoryTile=supportTile(memoryRow,"内存使用率",false,0);supportMemory=tileValue(memoryTile);
        supportMemoryBar=new com.google.android.material.progressindicator.LinearProgressIndicator(this);
        supportMemoryBar.setMax(100);supportMemoryBar.setIndicatorColor(0xff96e1ce);supportMemoryBar.setTrackColor(0xff405163);
        supportMemoryBar.setTrackThickness(dp(4));supportMemoryBar.setTrackCornerRadius(dp(2));
        supportMemoryBar.setVisibility(View.INVISIBLE);
        LinearLayout.LayoutParams memoryP=new LinearLayout.LayoutParams(-1,dp(4));memoryP.topMargin=dp(8);memoryTile.addView(supportMemoryBar,memoryP);
        separator(content,8);add(content,heading("会话诊断"),0);
        LinearLayout diagnostics=horizontal();add(content,diagnostics,6);
        LinearLayout pass=supportTile(diagnostics,"通过",true,0),summary=supportTile(diagnostics,"摘要",true,6),issues=supportTile(diagnostics,"警告",true,6);
        supportPass=tileValue(pass);supportSummary=tileValue(summary);supportIssues=tileValue(issues);
        issues.setContentDescription("查看警告和错误");issues.setTooltipText("警告 / 错误");issues.setOnClickListener(x->showWarningLog());
        pane.setVisibility(View.GONE);return pane;
    }
    private int actionFabGravity(){return Gravity.BOTTOM|(wideNav?Gravity.RIGHT:Gravity.CENTER_HORIZONTAL);}
    private FrameLayout.LayoutParams actionFabParams(){
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(dp(ACTION_SIZE),dp(ACTION_SIZE),actionFabGravity());
        p.rightMargin=wideNav?dp(fabMargin):0;p.bottomMargin=fabBottomMargin();return p;
    }
    private void positionActionFab(){
        for(FloatingActionButton fab:new FloatingActionButton[]{miningActionFab,logActionFab}){
            if(fab==null||!(fab.getLayoutParams() instanceof FrameLayout.LayoutParams))continue;
            FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)fab.getLayoutParams();
            if(p.gravity!=actionFabGravity()||p.bottomMargin!=fabBottomMargin()||p.rightMargin!=(wideNav?dp(fabMargin):0))fab.setLayoutParams(actionFabParams());
            fab.setTranslationX(!wideNav&&sideBySide?phoneFabCenterOffset():0);
        }
    }
    private static final android.view.animation.Interpolator MOTION_ENTER=new android.view.animation.PathInterpolator(.05f,.7f,.1f,1f);
    private static final android.view.animation.Interpolator MOTION_EXIT=new android.view.animation.PathInterpolator(.3f,0f,.8f,.15f);
    private static final android.view.animation.Interpolator MOTION_STANDARD=new android.view.animation.PathInterpolator(.2f,0f,0f,1f);
    private boolean motionEnabled(){return android.animation.ValueAnimator.areAnimatorsEnabled()&&!isDestroyed();}

    private int copyMenuRightMargin(){
        if(wideNav)return dp(fabMargin);
        int width=insetRoot.getWidth()-insetRoot.getPaddingLeft()-insetRoot.getPaddingRight();
        int offset=sideBySide?phoneFabCenterOffset():0;
        return Math.max(dp(8),width/2-offset-dp(ACTION_SIZE)/2);
    }
    // Material retains shape, ripple, elevation and touch target. The glyph
    // is independent of the internal ImageView MATRIX and image-scale animator.
    private final class ContextActionFab extends FloatingActionButton {
        private android.graphics.drawable.Drawable glyph,pickaxe;
        private android.animation.ValueAnimator glyphMotion;
        private int glyphId;
        private float stopProgress=0f,closeProgress=0f;
        private final android.graphics.Paint copyPaint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path copyPath=new android.graphics.Path();
        private final android.graphics.Paint crossPaint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.animation.ArgbEvaluator colorEvaluator=new android.animation.ArgbEvaluator();
        ContextActionFab(){super(MainActivity.this);}
        private android.graphics.drawable.Drawable loadGlyph(int res,int color){
            android.graphics.drawable.Drawable image=androidx.appcompat.content.res.AppCompatResources.getDrawable(MainActivity.this,res);
            if(image!=null){image=image.mutate();image.setTint(color);image.setAlpha(255);}
            return image;
        }
        private boolean isMiningGlyph(int res){return res==R.drawable.ic_pickaxe_mining||res==R.drawable.ic_stop_mining;}
        private boolean isCopyGlyph(int res){return res==R.drawable.ic_copy_menu||res==R.drawable.ic_close_menu;}
        void showGlyph(int res,boolean animate){
            if(glyphId==res)return;
            int previousId=glyphId;glyphId=res;
            if(glyphMotion!=null){android.animation.ValueAnimator previous=glyphMotion;glyphMotion=null;previous.cancel();}
            boolean mining=isMiningGlyph(res),stop=res==R.drawable.ic_stop_mining;
            if(isCopyGlyph(res)){
                glyph=null;setBackgroundTintList(ColorStateList.valueOf(0xff96e1ce));
                final float end=res==R.drawable.ic_close_menu?1f:0f;
                if(animate&&isCopyGlyph(previousId)&&isShown()&&motionEnabled()&&Math.abs(closeProgress-end)>.001f){
                    android.animation.ValueAnimator animator=android.animation.ValueAnimator.ofFloat(closeProgress,end);
                    glyphMotion=animator;animator.setDuration(Math.max(85L,Math.round(280f*Math.abs(end-closeProgress))));animator.setInterpolator(MOTION_STANDARD);
                    animator.addUpdateListener(x->{if(glyphMotion==animator){closeProgress=(Float)x.getAnimatedValue();invalidate();}});
                    animator.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator x){
                        if(glyphMotion==animator){glyphMotion=null;closeProgress=end;invalidate();}
                    }});animator.start();
                }else{closeProgress=end;invalidate();}
                return;
            }
            if(!mining){
                glyph=loadGlyph(res,0xff00382e);setBackgroundTintList(ColorStateList.valueOf(0xff96e1ce));invalidate();return;
            }
            if(pickaxe==null)pickaxe=loadGlyph(R.drawable.ic_pickaxe_mining,0xff00382e);
            final float end=stop?1f:0f;
            if(animate&&isMiningGlyph(previousId)&&isShown()&&motionEnabled()){
                android.animation.ValueAnimator animator=android.animation.ValueAnimator.ofFloat(stopProgress,end);
                glyphMotion=animator;animator.setDuration(320);animator.setInterpolator(MOTION_STANDARD);
                animator.addUpdateListener(x->{if(glyphMotion==animator){stopProgress=(Float)x.getAnimatedValue();applyMiningColors();}});
                animator.addListener(new android.animation.AnimatorListenerAdapter(){
                    @Override public void onAnimationEnd(android.animation.Animator x){if(glyphMotion==animator){glyphMotion=null;stopProgress=end;applyMiningColors();}}
                });animator.start();
            }else{stopProgress=end;applyMiningColors();}
        }
        private void applyMiningColors(){
            setBackgroundTintList(ColorStateList.valueOf((Integer)colorEvaluator.evaluate(stopProgress,0xff96e1ce,0xffffb4ab)));invalidate();
        }
        private float between(float from,float to,float p){return from+(to-from)*p;}
        private void drawCopyMorph(android.graphics.Canvas canvas){
            float p=closeProgress,k=Math.max(0f,1f-p*1.6f);
            copyPaint.setColor(0xff00382e);copyPaint.setStyle(android.graphics.Paint.Style.STROKE);copyPaint.setStrokeWidth(1.8f);copyPaint.setStrokeCap(android.graphics.Paint.Cap.ROUND);copyPaint.setStrokeJoin(android.graphics.Paint.Join.ROUND);
            // Rear sheet retracts into the front sheet before the two bent
            // contours unfold into the diagonals of a centered close glyph.
            if(k>0f){int rear=canvas.save();canvas.translate(8f*(1f-k),8f*(1f-k));canvas.scale(k,k);copyPaint.setAlpha(Math.round(255*k));
                copyPath.reset();copyPath.moveTo(15f,4f);copyPath.lineTo(5f,4f);copyPath.quadTo(4f,4f,4f,5f);copyPath.lineTo(4f,16f);canvas.drawPath(copyPath,copyPaint);canvas.restoreToCount(rear);}
            copyPaint.setAlpha(255);int front=canvas.save();canvas.rotate((float)(-12*Math.sin(p*Math.PI)),12f,12f);
            copyPath.reset();copyPath.moveTo(between(8f,6f,p),between(8f,6f,p));copyPath.lineTo(between(20f,12f,p),between(8f,12f,p));copyPath.lineTo(between(20f,18f,p),between(21f,18f,p));canvas.drawPath(copyPath,copyPaint);
            copyPath.reset();copyPath.moveTo(between(8f,18f,p),between(8f,6f,p));copyPath.lineTo(between(8f,12f,p),between(21f,12f,p));copyPath.lineTo(between(20f,6f,p),between(21f,18f,p));canvas.drawPath(copyPath,copyPaint);canvas.restoreToCount(front);
        }
        @Override protected void onDraw(android.graphics.Canvas canvas){
            super.onDraw(canvas);
            float unit=dp(24)/24f;int save=canvas.save();
            canvas.translate((getWidth()-dp(24))/2f,(getHeight()-dp(24))/2f);canvas.scale(unit,unit);
            if(isMiningGlyph(glyphId)&&pickaxe!=null){
                float p=stopProgress,scale=1f-.22f*p;
                int ink=(Integer)colorEvaluator.evaluate(p,0xff00382e,0xff690005);
                pickaxe.setTint(ink);pickaxe.setBounds(0,0,24,24);
                int shape=canvas.save();canvas.translate(.44f*p,.44f*p);canvas.scale(scale,scale);pickaxe.draw(canvas);canvas.restoreToCount(shape);
                // Grow each diagonal from the center of the X. On reversal
                // the same path contracts while the pickaxe returns to center.
                float length=Math.max(0f,Math.min(1f,(p-.12f)/.88f));
                if(length>0f){
                    crossPaint.setColor(ink);crossPaint.setStrokeWidth(2.5f);crossPaint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                    float center=18.65f,half=2.85f*length;
                    canvas.drawLine(center-half,center-half,center+half,center+half,crossPaint);
                    canvas.drawLine(center+half,center-half,center-half,center+half,crossPaint);
                }
            }else if(isCopyGlyph(glyphId)){drawCopyMorph(canvas);}
            else if(glyph!=null){glyph.setBounds(0,0,24,24);glyph.draw(canvas);}
            canvas.restoreToCount(save);
        }
    }
    private FloatingActionButton newActionFab(int icon,String description){
        ContextActionFab fab=new ContextActionFab();
        fab.setId(View.generateViewId());
        fab.setSize(FloatingActionButton.SIZE_NORMAL);
        fab.setUseCompatPadding(false);
        fab.setShapeAppearanceModel(fab.getShapeAppearanceModel().toBuilder().setAllCornerSizes(new com.google.android.material.shape.RelativeCornerSize(0.5f)).build());
        fab.setImageDrawable(null);fab.showGlyph(icon,false);
        fab.setContentDescription(description);fab.setTooltipText(description);return fab;
    }
    private void copySummary(){
        String contents;synchronized(logLock){contents=summaryTail.toString();}
        ClipboardManager c=(ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
        c.setPrimaryClip(ClipData.newPlainText("Andromining summary",contents));Toast.makeText(this,"摘要已复制",Toast.LENGTH_SHORT).show();
    }
    private void showWarningLog(){
        StringBuilder result=new StringBuilder();String source;synchronized(logLock){source=logTail.toString();}
        for(String line:source.split("\\n"))if(isIssue(line)){if(result.length()>16000)break;result.append(line).append('\n');}
        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("警告 / 错误").setMessage(result.length()==0?"最近缓冲区暂无警告或错误":result.toString()).setPositiveButton("关闭",null).show();
    }
    private void openCopyMenu(){
        if(copyOverlay!=null||fabSwitching||pageId!=3)return;
        hideEditorKeyboard();
        FrameLayout overlay=new FrameLayout(this);
        View shade=new View(this);shade.setBackgroundColor(0x88000000);overlay.addView(shade,new FrameLayout.LayoutParams(-1,-1));shade.setOnClickListener(v->animateCloseCopyMenu(null));
        LinearLayout menu=vertical(0);menu.setGravity(Gravity.RIGHT);
        FrameLayout.LayoutParams mp=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.RIGHT);
        mp.rightMargin=copyMenuRightMargin();mp.bottomMargin=fabBottomMargin()+dp(60);
        overlay.addView(menu,mp);
        String[] labels={"复制摘要","复制完整日志","导出 .log"};
        int[] icons={R.drawable.ic_summary_copy,R.drawable.ic_copy_menu,R.drawable.ic_export_log};
        Runnable[] actions={this::copySummary,this::copyFullLog,this::exportLog};
        copyMenuItems.clear();copyMenuClosing=false;
        for(int i=0;i<labels.length;i++){
            final Runnable run=actions[i];MaterialButton item=action(labels[i],false);
            item.setIconResource(icons[i]);item.setIconSize(dp(24));item.setIconPadding(dp(12));
            item.setIconTint(ColorStateList.valueOf(0xffc5f1e5));item.setTextColor(0xffc5f1e5);
            item.setBackgroundTintList(ColorStateList.valueOf(0xff284b46));item.setCornerRadius(dp(28));
            item.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);item.setElevation(dp(3));
            LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-2,dp(56));ip.bottomMargin=dp(8);menu.addView(item,ip);
            item.setOnClickListener(v->animateCloseCopyMenu(run));copyMenuItems.add(item);
        }
        copyOverlay=overlay;logContent.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        logFrame.addView(overlay,new FrameLayout.LayoutParams(-1,-1));syncPrimaryFab();
        if(copyBack!=null)copyBack.setEnabled(true);
        if(motionEnabled()){
            shade.setAlpha(0);shade.animate().alpha(1).setDuration(180).setInterpolator(MOTION_ENTER).start();
            for(int i=0;i<copyMenuItems.size();i++){
                View item=copyMenuItems.get(i);int order=copyMenuItems.size()-1-i;
                item.setAlpha(0);item.setScaleX(.65f);item.setScaleY(.65f);item.setTranslationY(dp(16+order*16));item.setEnabled(false);
                item.post(()->{if(copyOverlay!=overlay||copyMenuClosing)return;item.setPivotX(item.getWidth());item.setPivotY(item.getHeight());
                    item.animate().alpha(1).scaleX(1).scaleY(1).translationY(0).setStartDelay(order*30L).setDuration(220).setInterpolator(MOTION_ENTER)
                        .withEndAction(()->{if(copyOverlay==overlay&&!copyMenuClosing)item.setEnabled(true);}).start();});
            }
        }
        primaryFab.requestFocus();
    }
    private void animateCloseCopyMenu(Runnable after){
        if(copyOverlay==null||copyMenuClosing)return;
        if(!motionEnabled()){closeCopyMenu();if(after!=null)after.run();return;}
        copyMenuClosing=true;View overlay=copyOverlay;syncPrimaryFab();
        View shade=((FrameLayout)overlay).getChildAt(0);shade.animate().cancel();shade.animate().alpha(0).setDuration(150).setInterpolator(MOTION_EXIT).start();
        for(int i=0;i<copyMenuItems.size();i++){
            View item=copyMenuItems.get(i);item.setEnabled(false);item.animate().cancel();
            android.view.ViewPropertyAnimator exit=item.animate().alpha(0).scaleX(.65f).scaleY(.65f).translationY(dp(32-i*8)).setStartDelay(i*20L).setDuration(150).setInterpolator(MOTION_EXIT);
            if(i==copyMenuItems.size()-1)exit.withEndAction(()->{if(copyOverlay==overlay){closeCopyMenu();if(after!=null)after.run();}});
            exit.start();
        }
    }
    private void closeCopyMenu(){
        if(copyOverlay==null)return;
        View overlay=copyOverlay;copyOverlay=null;copyMenuClosing=false;
        for(View item:copyMenuItems)item.animate().cancel();copyMenuItems.clear();
        logFrame.removeView(overlay);
        logContent.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        syncPrimaryFab();if(copyBack!=null)copyBack.setEnabled(false);
    }
    // Keep the exact rendered snapshot while the reader is above the bottom.
    // The disk log and bounded ingestion buffers continue to receive every line.
    private boolean logAtBottom(){
        if(logScroll==null||logScroll.getChildCount()==0)return true;
        View child=logScroll.getChildAt(0);
        return child.getBottom()-(logScroll.getScrollY()+logScroll.getHeight()-logScroll.getPaddingBottom())<=dp(3);
    }
    private void handleLogScroll(int y,int oldY){
        if(logPaneAnimating||logTailLayoutPending||!logScroll.isShown()||y==oldY)return;
        if(logAtBottom()){
            boolean resumed=!followLog;followLog=true;
            if(resumed&&!logFingerDown)logScroll.post(()->refreshLog(false));
        }else if(y<oldY){followLog=false;}
    }
    private void finishLogGesture(){
        logFingerDown=false;
        if(!logAtBottom())followLog=false;
        else{followLog=true;logScroll.post(()->refreshLog(false));}
    }
    private void scrollLatestAfterLayout(){
        final int epoch=++logTailGeneration;logTailLayoutPending=true;
        android.view.ViewTreeObserver observer=logScroll.getViewTreeObserver();
        observer.addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){
            @Override public boolean onPreDraw(){
                android.view.ViewTreeObserver current=logScroll.getViewTreeObserver();
                if(current.isAlive())current.removeOnPreDrawListener(this);
                if(epoch!=logTailGeneration)return true;
                if(followLog&&!logFingerDown&&logScroll.isShown()&&logScroll.getChildCount()>0){
                    int bottom=logScroll.getChildAt(0).getBottom()-logScroll.getHeight()+logScroll.getPaddingBottom();
                    logScroll.scrollTo(0,Math.max(0,bottom));
                }
                logTailLayoutPending=false;return true;
            }
        });
        logScroll.invalidate();
    }
    private void selectLogMode(int mode){
        logMode=mode;followLog=true;
        if(logModeGroup!=null&&mode>=0&&mode<logFilters.size()){
            int id=logFilters.get(mode).getId();if(logModeGroup.getCheckedButtonId()!=id)logModeGroup.check(id);
        }
        refreshLog(true);
    }
    private void syncFab(){
        syncPrimaryFab();lastOverviewUi=0;refreshOverview();refreshBridgeUi();
    }
    private void updateFabIcon(FloatingActionButton fab,int icon,boolean animate){
        ((ContextActionFab)fab).showGlyph(icon,animate);
    }
    private void resetFab(FloatingActionButton fab,boolean visible){
        fab.animate().cancel();fab.animate().setStartDelay(0);fab.setScaleX(1);fab.setScaleY(1);
        fab.setAlpha(fab.isEnabled()?1f:.55f);fab.setVisibility(visible?View.VISIBLE:View.GONE);fab.setClickable(visible);if(visible)fab.invalidate();
    }
    private void syncPrimaryFab(){
        if(miningActionFab==null||logActionFab==null)return;
        boolean logs=pageId==3,stopping=!running&&engineBusy.get();
        boolean enabled=running||(!stopping&&!importBusy.get()&&!bridgeUnsafe&&(bridge==null||!bridge.busy()||bridgeTask!=null));
        String label=running?"停止挖矿":stopping?"停止中…":importBusy.get()?(deletingPayloads?"删除中…":"导入中…"):"开始挖矿";
        if(importAccountButton!=null)importAccountButton.setEnabled(accountEditable());
        miningActionFab.setEnabled(enabled);miningActionFab.setContentDescription(label);miningActionFab.setTooltipText(label);
        updateFabIcon(miningActionFab,running||stopping?R.drawable.ic_stop_mining:R.drawable.ic_pickaxe_mining,true);
        boolean menuExpanded=copyOverlay!=null&&!copyMenuClosing;
        String logLabel=menuExpanded?"关闭复制菜单":"复制与导出";
        logActionFab.setContentDescription(logLabel);logActionFab.setTooltipText(logLabel);
        updateFabIcon(logActionFab,menuExpanded?R.drawable.ic_close_menu:R.drawable.ic_copy_menu,logs);
        FloatingActionButton target=logs?logActionFab:miningActionFab,old=primaryFab;
        boolean visible=!editingIme;
        if(!visible){
            ++fabSwitchEpoch;fabSwitching=false;primaryFab=target;resetFab(miningActionFab,false);resetFab(logActionFab,false);return;
        }
        if(old==target){
            if(!fabSwitching){resetFab(target,true);resetFab(logs?miningActionFab:logActionFab,false);}return;
        }
        final int epoch=++fabSwitchEpoch;
        if(fabSwitching){
            // Rapid reversal: the previously selected destination may not yet
            // be on screen. Cancel both animators, then use a single settled FAB.
            fabSwitching=false;primaryFab=target;
            resetFab(miningActionFab,target==miningActionFab);resetFab(logActionFab,target==logActionFab);return;
        }
        fabSwitching=false;primaryFab=target;
        target.animate().cancel();
        if(old==null||!old.isShown()||!motionEnabled()){if(old!=null)resetFab(old,false);resetFab(target,true);return;}
        fabSwitching=true;old.animate().cancel();old.setClickable(false);target.setClickable(false);target.setVisibility(View.GONE);
        old.animate().scaleX(0).scaleY(0).alpha(0).setDuration(100).setInterpolator(MOTION_EXIT).withEndAction(()->{
            if(epoch!=fabSwitchEpoch)return;resetFab(old,false);
            target.setScaleX(0);target.setScaleY(0);target.setAlpha(0);target.setVisibility(View.VISIBLE);
            target.animate().scaleX(1).scaleY(1).alpha(target.isEnabled()?1f:.55f).setDuration(200).setInterpolator(MOTION_ENTER).withEndAction(()->{
                if(epoch==fabSwitchEpoch){fabSwitching=false;target.setClickable(true);target.setAlpha(target.isEnabled()?1f:.55f);}
            }).start();
        }).start();
    }
    private void onPrimaryFabClick(){
        if(fabSwitching||payloadManager!=null||anchoredConfirmOpen)return;
        if(pageId==3){if(copyOverlay!=null)animateCloseCopyMenu(null);else openCopyMenu();return;}
        if(running){halt("手动停止");return;}
        begin();
        if(pageId==2&&!running&&!engineBusy.get()){
            CharSequence message=state.getText();
            if(message!=null&&message.length()>0)Toast.makeText(this,message,Toast.LENGTH_SHORT).show();
        }
    }
    private void columns(LinearLayout row,LinearLayout left,LinearLayout right,boolean expanded){
        row.setOrientation(expanded?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp=expanded?new LinearLayout.LayoutParams(0,-2,3):new LinearLayout.LayoutParams(-1,-2);
        LinearLayout.LayoutParams rp=expanded?new LinearLayout.LayoutParams(0,-2,2):new LinearLayout.LayoutParams(-1,-2);
        if(expanded)rp.setMarginStart(dp(16));else rp.topMargin=dp(16);
        left.setLayoutParams(lp);right.setLayoutParams(rp);
    }
    private void syncNavigationInset(){
        if(insetRoot==null)return;
        // Draw through both transparent system bars. Only the IME can reduce
        // the content viewport. System bars inset controls, not the root.
        int keyboard=editingIme?imeBottom:0;
        if(insetRoot.getPaddingBottom()!=keyboard||insetRoot.getPaddingTop()!=0)insetRoot.setPadding(insetRoot.getPaddingLeft(),0,insetRoot.getPaddingRight(),keyboard);
        if(topBar!=null){
            int height=dp(wideNav?64:56)+systemTop;
            if(topBar.getLayoutParams().height!=height){topBar.getLayoutParams().height=height;topBar.requestLayout();}
            if(topBar.getPaddingTop()!=systemTop)topBar.setPadding(topBar.getPaddingLeft(),systemTop,topBar.getPaddingRight(),0);
        }
        if(sidebar!=null){
            int bottom=dp(12)+bottomSystemClearance(),top=dp(12)+systemTop;
            if(sidebar.getPaddingTop()!=top||sidebar.getPaddingBottom()!=bottom)sidebar.setPadding(dp(12),top,dp(12),bottom);
        }
        int clearance=bottomOverlayClearance();
        if(floatingNavHost!=null&&floatingNavHost.getLayoutParams() instanceof FrameLayout.LayoutParams){
            FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)floatingNavHost.getLayoutParams();
            int bottom=dp(FLOAT_NAV_BOTTOM)+bottomSystemClearance();
            if(p.bottomMargin!=bottom){p.bottomMargin=bottom;floatingNavHost.setLayoutParams(p);}
        }
        // End padding belongs to scroll content, not the viewport.
        int endPadding=dp(pageContentPad)+clearance;
        if(!editingIme&&(wideNav||!sideBySide))endPadding=Math.max(endPadding,fabBottomMargin()+dp(ACTION_SIZE+8));
        if(homeContent!=null&&homeContent.getPaddingBottom()!=endPadding)
            homeContent.setPadding(homeContent.getPaddingLeft(),homeContent.getPaddingTop(),homeContent.getPaddingRight(),endPadding);
        if(settingsContent!=null&&settingsContent.getPaddingBottom()!=endPadding)
            settingsContent.setPadding(settingsContent.getPaddingLeft(),settingsContent.getPaddingTop(),settingsContent.getPaddingRight(),endPadding);
        if(logPageContent!=null){
            int bottom=logPageBottom();
            if(logPageContent.getPaddingBottom()!=bottom)logPageContent.setPadding(logPageContent.getPaddingLeft(),logPageContent.getPaddingTop(),logPageContent.getPaddingRight(),bottom);
        }
        positionActionFab();syncPrimaryFab();
        if(logSupportScroll!=null){int clearance=wideNav&&!editingIme?dp(ACTION_SIZE+8):0;if(logSupportScroll.getPaddingBottom()!=clearance)logSupportScroll.setPadding(0,0,0,clearance);}
        if(logScroll!=null){
            // Only the copy FAB overlap needs scroll-end clearance now; the
            // navigation and system regions are outside the log card.
            int bottom=editingIme?0:wideNav?(tabletSupportVisible()&&!logPaneAnimating?0:dp(ACTION_SIZE+8)):sideBySide?0:Math.max(0,fabBottomMargin()+dp(ACTION_SIZE)-logPageBottom()-dp(6));
            if(logScroll.getPaddingBottom()!=bottom){
                logScroll.setPadding(logScroll.getPaddingLeft(),logScroll.getPaddingTop(),logScroll.getPaddingRight(),bottom);
                if(followLog&&logScroll.isShown())scrollLatestAfterLayout();
            }
        }
    }
    private void updateNavVisibility(){
        floatingNavHost.setVisibility(!wideNav&&!editingIme?View.VISIBLE:View.GONE);
        sidebar.setVisibility(wideNav?View.VISIBLE:View.GONE);
        rail.setVisibility(wideNav&&!expandedNav?View.VISIBLE:View.GONE);
        wideMenu.setVisibility(expandedNav?View.VISIBLE:View.GONE);
        sideWord.setVisibility(expandedNav?View.VISIBLE:View.GONE);syncNavigationInset();
    }
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        tabletPanePreferred=getPreferences(0).getBoolean("tabletLogSupportPane",true);
        thermalMonitor=new ThermalMonitor(this);
        // One explicit edge-to-edge owner; avoid decor fitting and root padding both
        // subtracting the IME height on Android 15/16 and vendor builds.
        WindowCompat.setDecorFitsSystemWindows(getWindow(),false);
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        getWindow().setNavigationBarColor(android.graphics.Color.TRANSPARENT);
        if(Build.VERSION.SDK_INT>=29){getWindow().setStatusBarContrastEnforced(false);getWindow().setNavigationBarContrastEnforced(false);}
        WindowCompat.getInsetsController(getWindow(),getWindow().getDecorView()).setAppearanceLightStatusBars(false);
        WindowCompat.getInsetsController(getWindow(),getWindow().getDecorView()).setAppearanceLightNavigationBars(false);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                |WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        FrameLayout root=new FrameLayout(this);insetRoot=root;
        root.setFocusableInTouchMode(true);
        root.setBackgroundColor(MaterialColors.getColor(root,com.google.android.material.R.attr.colorSurface,0xff101824));setContentView(root);
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.HORIZONTAL);root.addView(body,new FrameLayout.LayoutParams(-1,-1));
        sidebar=vertical(12);sidebar.setBackgroundColor(0xff17212d);body.addView(sidebar,new LinearLayout.LayoutParams(dp(88),-1));sidebar.setVisibility(View.GONE);
        LinearLayout sideBrand=vertical(0);sideBrand.setGravity(Gravity.CENTER_HORIZONTAL);sideBrand.setPadding(0,dp(16),0,dp(12));add(sidebar,sideBrand,0);
        ImageView sideLogo=brandLogo(48);sideBrand.addView(sideLogo);sideLogo.setOnLongClickListener(v->{showAppVersion();return true;});
        sideWord=text("Andromining",19);sideWord.setTypeface(Typeface.create(UI_FONT,500,false));sideWord.setGravity(Gravity.CENTER);add(sideBrand,sideWord,8);
        separator(sidebar,12);
        wideMenu=vertical(0);add(sidebar,wideMenu,0);wideMenu.setVisibility(View.GONE);
        rail=new NavigationRailView(this);rail.setBackgroundColor(0xff17212d);sidebar.addView(rail,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout workspace=vertical(0);body.addView(workspace,new LinearLayout.LayoutParams(0,-1,1));
        LinearLayout toolbar=horizontal();topBar=toolbar;toolbar.setPadding(dp(24),systemTop,dp(24),0);
        LinearLayout brand=vertical(0);toolbarBrand=brand;LinearLayout.LayoutParams brandP=new LinearLayout.LayoutParams(0,-2,1);toolbar.addView(brand,brandP);
        pageTitle=text("概览",26);pageTitle.setTypeface(Typeface.create(UI_FONT,500,false));add(brand,pageTitle,0);pageTitle.setOnLongClickListener(v->{showAppVersion();return true;});
        // Compact Material search surface in the top app bar, visible on Logs only.
        logSearchHost=horizontal();logSearchHost.setBackground(panel(0xff253140,24));
        toolbar.addView(logSearchHost,new LinearLayout.LayoutParams(0,dp(48),1));
        logSearch=new androidx.appcompat.widget.AppCompatEditText(this);
        logSearch.setSingleLine(true);logSearch.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        logSearch.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        logSearch.setTextSize(14);logSearch.setTypeface(UI_FONT);logSearch.setTextColor(0xffe2eaf4);logSearch.setHintTextColor(0xffa6b4c4);logSearch.setHint("搜索日志");
        logSearch.setBackground(null);logSearch.setPaddingRelative(dp(12),0,dp(6),0);logSearch.setMinWidth(0);
        android.graphics.drawable.Drawable searchIcon=androidx.appcompat.content.res.AppCompatResources.getDrawable(this,R.drawable.ic_search_log);
        if(searchIcon!=null){searchIcon=searchIcon.mutate();searchIcon.setTint(0xffa6b4c4);searchIcon.setBounds(0,0,dp(20),dp(20));logSearch.setCompoundDrawablesRelative(searchIcon,null,null,null);logSearch.setCompoundDrawablePadding(dp(8));}
        logSearchHost.addView(logSearch,new LinearLayout.LayoutParams(0,-1,1));
        logSearchClear=new androidx.appcompat.widget.AppCompatImageButton(this);
        logSearchClear.setImageResource(R.drawable.ic_close_menu);logSearchClear.setImageTintList(ColorStateList.valueOf(0xffd5e0e8));
        logSearchClear.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x33ffffff),null,panel(0xffffffff,24)));
        logSearchClear.setContentDescription("清除搜索并收起");logSearchClear.setTooltipText("清除搜索并收起");logSearchClear.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        logSearchHost.addView(logSearchClear,new LinearLayout.LayoutParams(dp(48),-1));
        logSearchClear.setOnClickListener(v->{logSearch.setText("");hideEditorKeyboard();root.requestFocus();syncLogSearchChrome();});
        logSearch.setOnFocusChangeListener((v,focused)->syncLogSearchChrome());
        logSearch.setOnEditorActionListener((v,id,event)->{if(id==EditorInfo.IME_ACTION_SEARCH){hideEditorKeyboard();root.requestFocus();syncLogSearchChrome();return true;}return false;});
        logSearch.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){logQuery=s.toString().toLowerCase(Locale.ROOT);followLog=true;syncLogSearchChrome();refreshLog(true);}
            public void afterTextChanged(android.text.Editable e){}
        });
        logSearchHost.setVisibility(View.GONE);
        toolbarStatus=text("○  未运行",12);toolbarStatus.setSingleLine(true);toolbarStatus.setPadding(dp(10),dp(8),dp(10),dp(8));toolbarStatus.setBackground(panel(0xff222f3c,14));toolbar.addView(toolbarStatus,new LinearLayout.LayoutParams(-2,-2));
        syncLogSearchChrome();
        workspace.addView(toolbar,new LinearLayout.LayoutParams(-1,dp(64)));
        FrameLayout frame=new FrameLayout(this);workspace.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout home=vertical(16),settings=vertical(16),logs=vertical(16);
        homeContent=home;settingsContent=settings;logPageContent=logs;
        LinearLayout homeLeft=vertical(0),homeRight=vertical(0),settingsLeft=vertical(0),settingsRight=vertical(0);
        home.addView(homeLeft);home.addView(homeRight);settings.addView(settingsLeft);settings.addView(settingsRight);
        ScrollView dashboard=new ScrollView(this),config=new ScrollView(this);dashboard.setFillViewport(true);dashboard.setClipToPadding(false);config.setFillViewport(true);config.setClipToPadding(false);
        dashboard.addView(home);config.addView(settings);
        FrameLayout homeFrame=new FrameLayout(this);homeFrame.addView(dashboard,new FrameLayout.LayoutParams(-1,-1));
        logFrame=new FrameLayout(this);logFrame.addView(logs,new FrameLayout.LayoutParams(-1,-1));logContent=logs;
        frame.addView(homeFrame,new FrameLayout.LayoutParams(-1,-1));frame.addView(config,new FrameLayout.LayoutParams(-1,-1));frame.addView(logFrame,new FrameLayout.LayoutParams(-1,-1));
        threads=Math.max(1,Runtime.getRuntime().availableProcessors()/2);
        String soc=Build.VERSION.SDK_INT>=31?Build.SOC_MANUFACTURER+" "+Build.SOC_MODEL:Build.HARDWARE;
        LinearLayout hero=card(homeLeft,0);
        LinearLayout rateHeader=horizontal();add(hero,rateHeader,0);
        rateCaption=heading("算力");rateCaption.setSingleLine(true);
        rateHeader.addView(rateCaption,new LinearLayout.LayoutParams(-2,-2));
        LinearLayout ranges=horizontal();
        com.google.android.material.button.MaterialButtonToggleGroup rangeGroup=segments();
        int[] windows={60,300,900};String[] labels={"60秒","5分钟","15分钟"};
        for(int i=0;i<windows.length;i++){
            MaterialButton rb=segment(labels[i],windows[i]);
            rb.setTextSize(13);rb.setPaddingRelative(dp(4),0,dp(4),0);
            rangeGroup.addView(rb,new LinearLayout.LayoutParams(0,dp(48),1));
            if(i==0)rangeGroup.check(rb.getId());
        }
        ranges.addView(rangeGroup,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout.LayoutParams rangeP=new LinearLayout.LayoutParams(0,-2,1);rangeP.setMarginStart(dp(8));rateHeader.addView(ranges,rangeP);
        rate=text("—",44);rate.setTypeface(UI_BOLD);rate.setFontFeatureSettings("tnum");add(hero,rate,12);
        state=muted("未运行",13);add(hero,state,4);
        chart=new DashboardViews.RateChart(this);hero.addView(chart,new LinearLayout.LayoutParams(-1,dp(200)));
        rangeGroup.addOnButtonCheckedListener((group,id,checked)->{if(checked){View v=group.findViewById(id);if(v!=null)chart.setWindowSeconds((Integer)v.getTag());}});
        separator(hero,8);
        LinearLayout stats=new LinearLayout(this);stats.setOrientation(LinearLayout.HORIZONTAL);add(hero,stats,0);
        avgMetric=metric(stats,"60 秒均值");peakMetric=metric(stats,"本次采样峰值");sharesMetric=metric(stats,"接受 / 拒绝");
        details=muted("等待计算数据",12);details.setVisibility(View.GONE);add(hero,details,8);
        LinearLayout events=card(homeLeft,16);
        LinearLayout eventHeader=horizontal();add(events,eventHeader,0);eventHeader.addView(heading("最近运行事件"),new LinearLayout.LayoutParams(0,-2,1));
        MaterialButton eventDetail=action("查看原文",true);eventDetail.setTextSize(12);eventDetail.setOnClickListener(this::showEventDetails);trailing(eventHeader,eventDetail,8);
        separator(events,8);eventsView=muted("暂无运行事件",14);eventsView.setLineSpacing(dp(3),1f);eventsView.setMaxLines(9);add(events,eventsView,0);
        LinearLayout dev=card(homeRight,0);add(dev,heading("设备状态"),0);
        hardware=text(Build.MODEL+" · "+soc,12);add(dev,hardware,6);
        sensors=new DashboardViews.SensorGrid(this);add(dev,sensors,12);
        LinearLayout sessionCard=card(homeRight,16);add(sessionCard,heading("当前计算会话"),0);
        separator(sessionCard,10);
        LinearLayout sessionRow=horizontal();add(sessionCard,sessionRow,0);
        engine=sessionField(sessionRow,"币种",0);
        sessionBackend=sessionField(sessionRow,"计算后端",16);
        LinearLayout versionRow=horizontal();add(sessionCard,versionRow,14);
        sessionVersion=sessionField(versionRow,"载荷版本",0);
        effMetric=sessionField(versionRow,"净放电能效估算",16);
        separator(sessionCard,10);
        add(sessionCard,muted("矿池",12),0);sessionPool=text("未配置",14);sessionPool.setTextIsSelectable(true);add(sessionCard,sessionPool,4);
        View heroCard=(View)hero.getParent(),deviceCard=(View)dev.getParent(),eventCard=(View)events.getParent(),computeCard=(View)sessionCard.getParent();
        layoutOverview(home,homeLeft,homeRight,heroCard,deviceCard,eventCard,computeCard,false);
        LinearLayout form=card(settingsLeft,0);add(form,heading("矿池与账户"),0);add(form,muted("设置连接目标与收款地址",13),5);separator(form,10);
        pool=field(form,"矿池",android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        wallet=field(form,"钱包 / 收款地址",android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        pool.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        wallet.setImeOptions(EditorInfo.IME_ACTION_DONE);
        pool.setOnEditorActionListener((v,id,event)->{
            if(id==EditorInfo.IME_ACTION_NEXT){wallet.requestFocus();return true;}
            return false;
        });
        wallet.setOnEditorActionListener((v,id,event)->{
            if(id==EditorInfo.IME_ACTION_DONE){hideEditorKeyboard();root.requestFocus();return true;}
            return false;
        });
        pool.setText(getPreferences(0).getString("pool",""));
        wallet.setText(getPreferences(0).getString("wallet",""));
        android.text.TextWatcher autoSave=new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence t,int start,int count,int after){}
            public void onTextChanged(CharSequence t,int start,int before,int count){if(!applyingAccount)saveAccount();}
            public void afterTextChanged(android.text.Editable e){}
        };pool.addTextChangedListener(autoSave);wallet.addTextChangedListener(autoSave);
        LinearLayout accountActions=horizontal();accountActions.setBaselineAligned(false);add(form,accountActions,12);
        importAccountButton=action("导入配置",true);configActionIcon(importAccountButton,R.drawable.ic_clipboard_import);importAccountButton.setOnClickListener(x->importAccountClipboard());
        accountActions.addView(importAccountButton,new LinearLayout.LayoutParams(0,dp(48),1));
        ClipboardRippleButton exportAccount=new ClipboardRippleButton("导出配置","已导出",R.drawable.ic_clipboard_export,"配置已导出至剪贴板");styleAction(exportAccount,"导出配置",true);exportAccountButton=exportAccount;configActionIcon(exportAccount,R.drawable.ic_clipboard_export);exportAccount.setOnClickListener(x->exportAccountClipboard());
        LinearLayout.LayoutParams accountExportP=new LinearLayout.LayoutParams(0,dp(48),1);accountExportP.setMarginStart(dp(8));accountActions.addView(exportAccount,accountExportP);
        LinearLayout payloadCard=card(settingsRight,0);add(payloadCard,heading("算法载荷"),0);
        LinearLayout payloadInfo=vertical(14);payloadInfo.setBackground(panel(0xff253b40,14));add(payloadCard,payloadInfo,12);
        TextView selectedLabel=muted("当前载荷",12);selectedLabel.setTextColor(0xffa9e9d8);add(payloadInfo,selectedLabel,0);payloadLabel=text("未选择载荷",15);add(payloadInfo,payloadLabel,6);
        // Equal-height action slots, not text-baseline alignment: mixed
        // Latin/CJK labels can have different baselines and measured heights.
        LinearLayout payloadActions=horizontal();payloadActions.setBaselineAligned(false);
        add(payloadCard,payloadActions,8);
        importPayload=action("导入 AMP",true);configActionIcon((MaterialButton)importPayload,R.drawable.ic_amp_import);
        selectPayload=action("管理载荷",true);configActionIcon((MaterialButton)selectPayload,R.drawable.ic_payload_manage);selectPayload.setTextColor(0xffdce6f1);
        int payloadActionHeight=dp(Math.max(48,Math.round(48*Math.max(1f,getResources().getConfiguration().fontScale))));
        for(View view:new View[]{importPayload,selectPayload}){
            MaterialButton button=(MaterialButton)view;button.setGravity(Gravity.CENTER);button.setSingleLine(true);button.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,payloadActionHeight,1);
            if(view==selectPayload)p.setMarginStart(dp(8));payloadActions.addView(button,p);
        }
        LinearLayout runCard=card(settingsRight,16);add(runCard,heading("运行设置"),0);
        importPayload.setOnClickListener(v->{
            if(managementBlocked())return;
            showAnchoredConfirm(importPayload,"仅导入可信载荷","载荷包含原生可执行代码，当前开发版只校验文件 SHA-256，不验证发布者签名。请仅使用你信任的 GitHub 构建。",null,null,"选择文件",()->{if(!managementBlocked())openAmpPicker();});
        });
        selectPayload.setOnClickListener(v->choosePayload());
        extremeSwitch=new com.google.android.material.materialswitch.MaterialSwitch(this);
        extremeSwitch.setText("极限模式");extremeSwitch.setMinHeight(dp(48));add(runCard,extremeSwitch,12);
        add(runCard,muted("熄屏 / 后台持续计算。挖矿界面自动常亮，通知栏和应用内均可停止。",13),4);
        extremeSwitch.setOnCheckedChangeListener((v,checked)->{
            if(changingExtreme)return;
            if(running||engineBusy.get()||ExtremeSession.read(this)!=null){setExtremeChecked(extremeMode);return;}
            if(!checked){extremeMode=false;return;}
            setExtremeChecked(false);
            showAnchoredConfirm(extremeSwitch,"极限模式：高温与设备损耗警告",
                "持续满负荷挖矿可能产生高温、增加电池老化和硬件损耗，极端情况下可能损坏设备。请做好主动散热，避免在密闭空间、被褥上或无人看管时运行。离开界面和熄屏不会自动停止；请使用通知栏或应用内的停止按钮。系统温控、电池过热保护仍然有效，但无法保证设备不会受损。",null,null,"我已了解风险，开启",()->{
                    if(running||engineBusy.get()||ExtremeSession.read(this)!=null)return;
                    extremeMode=true;setExtremeChecked(true);
                    if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
                        requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},7502);
                });
        });
        separator(runCard,10);
        bridge=new AutoLabBridge(this,(id,file)->ui.post(()->acceptBridgeTask(id,file)));
        debugSwitch=new com.google.android.material.materialswitch.MaterialSwitch(this);
        debugSwitch.setText("调试模式");debugSwitch.setMinHeight(dp(48));add(runCard,debugSwitch,0);
        add(runCard,muted("通过已授权 ADB 自动运行 AMP 并回传日志，支持熄屏；启用时持续耗电。",13),4);
        debugStatus=muted("",12);add(runCard,debugStatus,6);debugStatus.setVisibility(View.GONE);
        debugPair=new ClipboardRippleButton("复制连接令牌","已复制",R.drawable.ic_copy_menu,"令牌已复制，仅提供给可信电脑");
        styleAction(debugPair,"复制连接令牌",true);configActionIcon(debugPair,R.drawable.ic_copy_menu);add(runCard,debugPair,8);debugPair.setVisibility(View.GONE);
        debugPair.setOnClickListener(v->{
            try{
                String token=bridge.token();if(token.isEmpty())return;
                ClipboardManager c=getSystemService(ClipboardManager.class);
                if(c==null)throw new IllegalStateException("剪贴板不可用");
                ClipData clip=ClipData.newPlainText("AutoLab token",token);
                android.os.PersistableBundle extras=new android.os.PersistableBundle();extras.putBoolean("android.content.extra.IS_SENSITIVE",true);clip.getDescription().setExtras(extras);
                c.setPrimaryClip(clip);debugPair.success();
            }catch(Exception ex){Toast.makeText(this,"复制令牌失败",Toast.LENGTH_SHORT).show();}
        });
        debugSwitch.setOnCheckedChangeListener((v,checked)->{
            if(changingDebug)return;
            if(running||engineBusy.get()||importBusy.get()||bridge.busy()||bridgeUnsafe){setDebugChecked(bridge.enabled());return;}
            if(!checked){disableLab();return;}
            setDebugChecked(false);
            showAnchoredConfirm(debugSwitch,"启用 ADB 调试模式",
                "允许持有本次随机令牌的已授权 ADB 主机安装可信 AMP 并启动挖矿。载荷包含原生代码；请勿将令牌或 ADB 授权交给不可信设备。熄屏仍保持连接并允许启动计算，持续消耗电量；请保持散热。关闭模式或退出应用后需要重新授权。",null,null,"启用",()->{
                    if(running||engineBusy.get()||importBusy.get()||bridge.busy()||bridgeUnsafe)return;
                    enableLab();
                });
        });
        try{String old=getPreferences(0).getString("payload","");for(PayloadStore.Payload item:PayloadStore.list(this))if(item.dir.getName().equals(old)){chosen=item;break;}}catch(Exception ignored){}
        showPayload();

        // The top bar owns search. No nested card or extra padding surrounds
        // the log reader; keep a diagnostics row only on expanded displays.
        LinearLayout logPanel=vertical(0);
        logs.addView(logPanel,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout logHeader=horizontal();logControlsHeader=logHeader;logHeader.setGravity(Gravity.CENTER_VERTICAL);
        logPanel.addView(logHeader,new LinearLayout.LayoutParams(-1,dp(48)));
        LinearLayout logBody=new LinearLayout(this);logBody.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams logBodyP=new LinearLayout.LayoutParams(-1,0,1);logBodyP.topMargin=dp(4);logPanel.addView(logBody,logBodyP);
        logScroll=new ScrollView(this){
            @Override public boolean dispatchTouchEvent(android.view.MotionEvent e){
                int action=e.getActionMasked();
                if(action==android.view.MotionEvent.ACTION_DOWN){logFingerDown=true;}
                boolean handled=super.dispatchTouchEvent(e);
                if(action==android.view.MotionEvent.ACTION_UP||action==android.view.MotionEvent.ACTION_CANCEL)finishLogGesture();
                return handled;
            }
        };
        logScroll.setFillViewport(true);logScroll.setClipToPadding(false);logScroll.setBackground(panel(0xff151e29,12));logScroll.setClipToOutline(true);
        logScroll.setOnScrollChangeListener((v,x,y,oldX,oldY)->handleLogScroll(y,oldY));
        logBody.addView(logScroll,new LinearLayout.LayoutParams(0,-1,1));
        log=text("暂无运行日志",12);log.setTypeface(Typeface.MONOSPACE);log.setTextColor(0xffdce6f1);log.setTextIsSelectable(true);log.setLineSpacing(dp(2),1f);
        log.setPadding(dp(6),dp(6),dp(6),dp(6));logScroll.addView(log);
        logSupportPane=createLogSupportPane();
        logSupportWidth=dp(280);
        logSupportSlot=new FrameLayout(this){
            @Override protected void onMeasure(int w,int h){
                // FrameLayout normally clamps a fixed-size child's width to
                // its parent. Explicitly retain full pane width during reveal.
                super.onMeasure(w,h);
                if(logSupportPane.getVisibility()!=View.GONE)logSupportPane.measure(
                    View.MeasureSpec.makeMeasureSpec(logSupportWidth,View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(getMeasuredHeight(),View.MeasureSpec.EXACTLY));
            }
        };
        logSupportSlot.setClipChildren(true);logSupportSlot.setClipToPadding(true);
        logSupportSlot.addView(logSupportPane,new FrameLayout.LayoutParams(logSupportWidth,-1,Gravity.RIGHT|Gravity.TOP));
        LinearLayout.LayoutParams supportP=new LinearLayout.LayoutParams(0,-1);logBody.addView(logSupportSlot,supportP);logSupportSlot.setVisibility(View.GONE);
        LinearLayout logTools=horizontal();logInlineTools=logTools;logTools.setPadding(dp(12),0,dp(12),0);
        logTools.setBackground(panel(0xff202d3b,12));
        logTools.setContentDescription("会话诊断");
        LinearLayout passRow=horizontal();logTools.addView(passRow,new LinearLayout.LayoutParams(0,-2,1));passCount=logCounter(passRow,"通过");
        View diagDivider1=new View(this);diagDivider1.setBackgroundColor(0xff405163);LinearLayout.LayoutParams dd1=new LinearLayout.LayoutParams(dp(1),dp(20));dd1.setMarginEnd(dp(10));logTools.addView(diagDivider1,dd1);
        LinearLayout sumRow=horizontal();logTools.addView(sumRow,new LinearLayout.LayoutParams(0,-2,1));summaryCount=logCounter(sumRow,"摘要");
        View diagDivider2=new View(this);diagDivider2.setBackgroundColor(0xff405163);LinearLayout.LayoutParams dd2=new LinearLayout.LayoutParams(dp(1),dp(20));dd2.setMarginEnd(dp(10));logTools.addView(diagDivider2,dd2);
        LinearLayout issueRow=horizontal();logTools.addView(issueRow,new LinearLayout.LayoutParams(0,-2,1));issueCount=logCounter(issueRow,"警告 / 错误");
        issueRow.setMinimumHeight(dp(48));issueRow.setOnClickListener(v->showWarningLog());
        LinearLayout.LayoutParams toolsP=new LinearLayout.LayoutParams(dp(352),dp(48));logHeader.addView(logTools,toolsP);
        logTools.setVisibility(View.GONE);
        // A single controls row on all sizes. On tablets the filters and
        // diagnostics occupy opposite ends; on phones filters fill the row.
        LinearLayout filterRow=horizontal();logFilterRow=filterRow;
        logHeader.addView(filterRow,0,new LinearLayout.LayoutParams(0,dp(48),1));
        View logControlsSpacer=new View(this);
        logHeader.addView(logControlsSpacer,1,new LinearLayout.LayoutParams(0,1,1));logControlsSpacer.setVisibility(View.GONE);
        tabletPaneToggle=action("",true);tabletPaneToggle.setMinWidth(0);tabletPaneToggle.setMinimumWidth(0);
        tabletPaneToggle.setPaddingRelative(0,0,0,0);tabletPaneToggle.setInsetTop(dp(4));tabletPaneToggle.setInsetBottom(dp(4));tabletPaneToggle.setStrokeWidth(0);
        tabletPaneToggle.setIconResource(R.drawable.ic_panel_collapse);tabletPaneToggle.setIconSize(dp(24));tabletPaneToggle.setIconPadding(0);tabletPaneToggle.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        tabletPaneToggle.setIconTint(ColorStateList.valueOf(0xffaab8ca));
        LinearLayout.LayoutParams toggleP=new LinearLayout.LayoutParams(dp(48),dp(48));toggleP.setMarginStart(dp(8));logHeader.addView(tabletPaneToggle,toggleP);
        tabletPaneToggle.setVisibility(View.GONE);
        tabletPaneToggle.setOnClickListener(x->{
            closeCopyMenu();tabletPanePreferred=!tabletPanePreferred;
            getPreferences(0).edit().putBoolean("tabletLogSupportPane",tabletPanePreferred).apply();
            applyTabletLogLayout(true);
        });
        String[] modes={"精简","完整缓冲","摘要"};
        logModeGroup=segments();filterRow.addView(logModeGroup,new LinearLayout.LayoutParams(0,dp(48),1));
        for(int i=0;i<modes.length;i++){
            MaterialButton filter=segment(modes[i],i);filter.setInsetTop(dp(4));filter.setInsetBottom(dp(4));logFilters.add(filter);
            logModeGroup.addView(filter,new LinearLayout.LayoutParams(0,dp(48),1));
        }
        logModeGroup.check(logFilters.get(0).getId());
        logModeGroup.addOnButtonCheckedListener((group,id,checked)->{if(checked){View v=group.findViewById(id);if(v!=null)selectLogMode((Integer)v.getTag());}});
        selectLogMode(0);
        // Enable the back callback only while the modal menu is displayed.
        copyBack=new androidx.activity.OnBackPressedCallback(false){
            @Override public void handleOnBackPressed(){animateCloseCopyMenu(null);}
        };
        getOnBackPressedDispatcher().addCallback(this,copyBack);
        navigation=new BottomNavigationView(this);
        navigation.getMenu().add(0,1,0,"概览").setIcon(R.drawable.ic_dashboard);
        navigation.getMenu().add(0,2,1,"配置").setIcon(R.drawable.ic_settings);
        navigation.getMenu().add(0,3,2,"日志").setIcon(R.drawable.ic_log);
        rail.getMenu().add(0,1,0,"概览").setIcon(R.drawable.ic_dashboard);
        rail.getMenu().add(0,2,1,"配置").setIcon(R.drawable.ic_settings);
        rail.getMenu().add(0,3,2,"日志").setIcon(R.drawable.ic_log);
        navigation.setLabelVisibilityMode(com.google.android.material.navigation.NavigationBarView.LABEL_VISIBILITY_UNLABELED);
        navigation.setItemIconSize(dp(24));navigation.setMinimumHeight(dp(56));navigation.setPadding(0,0,0,0);
        // Preserve navigation semantics, active indicator and accessibility; use a
        // compact floating surface as an app-specific M3 Expressive adaptation.
        floatingNavHost=new FrameLayout(this);
        floatingNavHost.setClipChildren(false);floatingNavHost.setClipToPadding(false);
        android.graphics.drawable.GradientDrawable navCapsule=new android.graphics.drawable.GradientDrawable();
        navCapsule.setColor(NAV_SURFACE);navCapsule.setCornerRadius(dp(28));
        floatingNavHost.setBackground(navCapsule);
        floatingNavHost.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
        navigation.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        ViewCompat.setBackgroundTintList(navigation,null);
        navigation.setElevation(0);
        floatingNavHost.addView(navigation,new FrameLayout.LayoutParams(-1,-1));
        // Only the capsule itself has a hit target. No full-width transparent
        // overlay intercepts touches or consumes measurement space.
        FrameLayout.LayoutParams floatingP=new FrameLayout.LayoutParams(dp(240),dp(FLOAT_NAV_HEIGHT),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        floatingP.bottomMargin=dp(FLOAT_NAV_BOTTOM);
        floatingNavHost.setElevation(dp(8));
        root.addView(floatingNavHost,floatingP);
        miningActionFab=newActionFab(R.drawable.ic_pickaxe_mining,"开始挖矿");
        logActionFab=newActionFab(R.drawable.ic_copy_menu,"复制与导出");
        for(FloatingActionButton fab:new FloatingActionButton[]{miningActionFab,logActionFab}){
            root.addView(fab,actionFabParams());fab.setVisibility(View.GONE);fab.setOnClickListener(v->onPrimaryFabClick());
        }
        syncPrimaryFab();
        config.setVisibility(View.GONE);logFrame.setVisibility(View.GONE);
        com.google.android.material.navigation.NavigationBarView.OnItemSelectedListener listener=item->{
            int id=item.getItemId();if(id==pageId)return true;
            if(payloadManager!=null||anchoredConfirmOpen)return false;
            closeCopyMenu();
            android.transition.TransitionManager.endTransitions(frame);
            if(motionEnabled()){
                com.google.android.material.transition.platform.MaterialFadeThrough fade=new com.google.android.material.transition.platform.MaterialFadeThrough();
                fade.addTarget(homeFrame);fade.addTarget(config);fade.addTarget(logFrame);fade.setDuration(300);
                android.transition.TransitionManager.beginDelayedTransition(frame,fade);
            }
            if(id!=3&&logPaneAnimating)applyTabletLogLayout(false);
            pageId=id;changePageHeading(id);hideEditorKeyboard();root.requestFocus();
            navigation.getMenu().findItem(id).setChecked(true);rail.getMenu().findItem(id).setChecked(true);
            homeFrame.setVisibility(id==1?View.VISIBLE:View.GONE);config.setVisibility(id==2?View.VISIBLE:View.GONE);logFrame.setVisibility(id==3?View.VISIBLE:View.GONE);syncPrimaryFab();
            if(id==3){
                // Show cached text immediately; do not rebuild the log in navigation callback.
                logFrame.post(()->{if(pageId==3&&!isDestroyed()){refreshLogSupport();refreshOverview();refreshLog(false);}});
            }else{logFingerDown=false;logTailLayoutPending=false;++logTailGeneration;}
            return true;
        };
        navigation.setOnItemSelectedListener(listener);rail.setOnItemSelectedListener(listener);setupWideMenu();
        ColorStateList navColors=new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{0xffa9e9d8,0xffaab8ca});
        navigation.setItemIconTintList(navColors);navigation.setItemTextColor(navColors);rail.setItemIconTintList(navColors);rail.setItemTextColor(navColors);
        navigation.setItemActiveIndicatorColor(ColorStateList.valueOf(0xff284b46));rail.setItemActiveIndicatorColor(ColorStateList.valueOf(0xff284b46));
        final int[] previousWidth={-1};
        root.addOnLayoutChangeListener((v,l,t,r,bot,ol,ot,orr,ob)->{
            int width=r-l-root.getPaddingLeft()-root.getPaddingRight();
            if(width<=0||width==previousWidth[0])return;previousWidth[0]=width;
            float widthDp=width/getResources().getDisplayMetrics().density;
            wideNav=widthDp>=600;expandedNav=widthDp>=1200;boolean expanded=widthDp>=900;
            // Center the entire pair, not just the navigation capsule. Keep 48dp
            // minimum destination widths; exceptionally narrow windows stack.
            sideBySide=width>=dp(144+ACTION_GAP+ACTION_SIZE+24);
            floatingNavWidth=Math.min(dp(240),Math.max(dp(144),width-dp(sideBySide?24+ACTION_GAP+ACTION_SIZE:24)));
            floatingP.width=floatingNavWidth;floatingNavHost.setLayoutParams(floatingP);
            floatingNavHost.setTranslationX(!wideNav&&sideBySide?-dp(ACTION_SIZE+ACTION_GAP)/2f:0);
            sidebar.getLayoutParams().width=dp(expandedNav?216:88);sidebar.requestLayout();
            sideBrand.setGravity(expandedNav?Gravity.START:Gravity.CENTER_HORIZONTAL);sideBrand.setPadding(expandedNav?dp(8):0,dp(16),0,dp(12));sideWord.setGravity(Gravity.START);
            wideMenu.setLayoutParams(new LinearLayout.LayoutParams(-1,expandedNav?0:-2,expandedNav?1:0));
            updateNavVisibility();layoutOverview(home,homeLeft,homeRight,heroCard,deviceCard,eventCard,computeCard,expanded);columns(settings,settingsLeft,settingsRight,expanded);
            pageContentPad=expanded?24:16;fabMargin=pageContentPad;
            int pad=dp(pageContentPad);home.setPadding(pad,0,pad,home.getPaddingBottom());settings.setPadding(pad,0,pad,settings.getPaddingBottom());int logPad=dp(wideNav?pageContentPad:8);logs.setPadding(logPad,0,logPad,logPageBottom());
            int workspaceDp=(int)(widthDp-(wideNav?(expandedNav?216:88):0));
            tabletSearchWidth=Math.max(144,Math.min(360,(int)(workspaceDp*0.42f)));
            int paneWidthDp=Math.min(340,Math.max(240,Math.round((workspaceDp-pageContentPad*2-12)*0.28f)));
            // Preserve at least 480dp for the primary reader; narrow tablet
            // windows fall back to full-width logs and the original copy FAB.
            tabletPaneAvailable=wideNav&&workspaceDp-pageContentPad*2-12-paneWidthDp>=480&&getResources().getConfiguration().fontScale<=1.40f;
            logSupportWidth=dp(paneWidthDp);
            showInlineLogDiagnostics=wideNav&&workspaceDp>=(tabletPaneAvailable?880:760)&&getResources().getConfiguration().fontScale<=1.30f;
            // One app-bar row on genuinely wide tablet workspaces. Keep the
            // previous two-row arrangement in split-screen and at large font scales.
            tabletSingleLogBar=wideNav&&workspaceDp-pageContentPad*2>=Math.ceil(790*Math.max(1f,getResources().getConfiguration().fontScale));
            LinearLayout.LayoutParams filterP=wideNav?new LinearLayout.LayoutParams(dp(tabletSingleLogBar?320:Math.min(336,Math.max(220,workspaceDp-48))),dp(48)):new LinearLayout.LayoutParams(0,dp(48),1);
            if(tabletSingleLogBar){
                filterP.setMarginStart(dp(16));
                if(filterRow.getParent()!=toolbar){detach(filterRow);toolbar.addView(filterRow,1,filterP);}else filterRow.setLayoutParams(filterP);
                if(tabletPaneToggle.getParent()!=toolbar){detach(tabletPaneToggle);toolbar.addView(tabletPaneToggle,toggleP);}
            }else{
                if(filterRow.getParent()!=logHeader){detach(filterRow);logHeader.addView(filterRow,0,filterP);}else filterRow.setLayoutParams(filterP);
                if(tabletPaneToggle.getParent()!=logHeader){detach(tabletPaneToggle);logHeader.addView(tabletPaneToggle,toggleP);}
            }
            for(MaterialButton filter:logFilters)filter.setTextSize(wideNav?14:12);
            logControlsSpacer.setVisibility(wideNav?View.VISIBLE:View.GONE);
            syncLogSearchChrome();closeCopyMenu();applyTabletLogLayout();
            toolbar.setPadding(pad,systemTop,pad,0);pageTitle.setTextSize(expanded?26:22);toolbar.getLayoutParams().height=dp(wideNav?64:56)+systemTop;toolbar.requestLayout();
            positionActionFab();
            logPanel.setPadding(0,0,0,0);
            // Keep filters compact on wide windows; the optional supporting pane is independent.
            logBodyP.topMargin=dp(wideNav?(tabletSingleLogBar?4:8):4);logBody.setLayoutParams(logBodyP);
            logModeGroup.setLayoutParams(new LinearLayout.LayoutParams(0,dp(48),1));
            float logSp=wideNav?14:12;
            if(Math.abs(log.getTextSize()-logSp*getResources().getDisplayMetrics().scaledDensity)>0.5f){log.setTextSize(logSp);shownRevision=-1;++logRenderEpoch;}
            log.setPadding(dp(wideNav?12:6),dp(wideNav?10:6),dp(wideNav?12:6),dp(wideNav?10:6));
            if(followLog&&logScroll.isShown())scrollLatestAfterLayout();
            positionActionFab();closeCopyMenu();syncNavigationInset();
            float contentDp=widthDp-(wideNav?(expandedNav?216:88):0)- (expanded?48:32);
            float heroDp=(expanded?(contentDp-16)*0.6f:contentDp)-40;
            boolean headerWide=heroDp>=220*Math.max(1f,getResources().getConfiguration().fontScale);
            rateHeader.setOrientation(headerWide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);rateHeader.setGravity(Gravity.CENTER_VERTICAL);
            rateCaption.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
            LinearLayout.LayoutParams rp=headerWide?new LinearLayout.LayoutParams(0,-2,1):new LinearLayout.LayoutParams(-1,-2);
            if(headerWide)rp.setMarginStart(dp(8));else rp.topMargin=dp(4);ranges.setLayoutParams(rp);
            chart.getLayoutParams().height=dp(expanded?216:180);chart.requestLayout();
        });
        // Consume insets at the root so Material children do not add them again.
        // The toolbar and scrollable form remain visible; only the navigation is
        // temporarily removed while an editor owns the IME.
        ViewCompat.setOnApplyWindowInsetsListener(root,(v,insets)->{
            Insets bars=insets.getInsets(WindowInsetsCompat.Type.systemBars()|WindowInsetsCompat.Type.displayCutout());
            Insets ime=insets.getInsets(WindowInsetsCompat.Type.ime());
            boolean editing=insets.isVisible(WindowInsetsCompat.Type.ime());
            systemTop=bars.top;systemBottom=bars.bottom;imeBottom=ime.bottom;
            v.setPadding(Math.max(bars.left,ime.left),0,Math.max(bars.right,ime.right),editing?imeBottom:0);
            if(editingIme!=editing){closeCopyMenu();if(!editing&&logSearch!=null&&logSearch.hasFocus()){logSearch.clearFocus();root.requestFocus();}}
            editingIme=editing;updateNavVisibility();syncLogSearchChrome();
            if(editing&&config.getVisibility()==View.VISIBLE){
                config.post(()->{
                    View focused=getCurrentFocus();
                    if(focused==pool||focused==wallet){
                        android.graphics.Rect r=new android.graphics.Rect();
                        focused.getDrawingRect(r);
                        focused.requestRectangleOnScreen(r,false);
                    }
                });
            }
            return WindowInsetsCompat.CONSUMED;
        });
        root.requestFocus();
        ViewCompat.requestApplyInsets(root);
        syncFab();
        restoreExtreme();
    }
    private final Pattern benchRate=Pattern.compile("([0-9]+(?:\\.[0-9]+)?) GMAC/s");
    private static boolean isSummary(String s){
        return s.startsWith("[SUMMARY]")||s.contains("bounded Pearl GEMM")||s.contains("引擎退出")||s.contains("WATCHDOG");
    }
    private static void addBounded(StringBuilder b,String s,int max){
        if(s.length()>=max){b.setLength(0);b.append(s,s.length()-max+1,s.length()).append('\n');return;}
        b.append(s).append('\n');
        if(b.length()>max){
            int cut=b.indexOf("\n",Math.min(b.length()-1,b.length()-max+max/8));
            b.delete(0,cut>=0?cut+1:b.length()-max);
        }
    }
    private static String compactLine(String s){
        if(s.startsWith("[JNI]")||s.startsWith("[PAYLOAD]")||s.startsWith("[DSP]")||s.startsWith("[ENGINE]"))return s;
        if(s.startsWith("[SUMMARY] SENSOR")||s.startsWith("[SUMMARY] DSP")||s.startsWith("[SUMMARY] RPC")||s.startsWith("[SUMMARY] TRANSPORT")||s.startsWith("[SUMMARY] BASE")||s.startsWith("[SUMMARY] COMPOUND"))return null;
        if(s.startsWith("[SUMMARY] LIVE_COMPOUND")){
            Matcher m=Pattern.compile("(?:^| )GMAC/s=([0-9.]+)").matcher(s);
            return m.find()?String.format(Locale.US,"吞吐  %.3f TMAC/s",Double.parseDouble(m.group(1))/1000):null;
        }
        if(s.startsWith("[SUMMARY] FIXED")&&s.contains("_LIVE"))return null;
        if(s.startsWith("[SUMMARY]")&&s.contains("_GATE")){
            if(s.contains("THREAD")&&!s.contains("oracle=0"))return null;
            if(s.contains("PASS")||s.contains("FAIL")||s.contains("FALLBACK"))return s.replace("[SUMMARY] ","").replaceAll(" mode=\\d+| uncached=\\d+| transport=\\d+| ring4=\\d+| compact=\\d+| fast=\\d+","");
        }
        if(s.startsWith("[SUMMARY] CORE")&&s.contains("_AB"))return null;
        if(s.startsWith("[SUMMARY]")&&s.contains("SELECTED"))return s.replace("[SUMMARY] ","");
        if(s.startsWith("[SUMMARY] POOL_SESSION_READY"))return "矿池已连接";
        if(s.startsWith("[SUMMARY] DEV_FEE_DISABLED"))return "开发费 0%";
        String lower=s.toLowerCase(Locale.ROOT);
        if(lower.contains("accepted")||lower.contains("rejected")||lower.contains("fail")||lower.contains("error")||lower.contains("watchdog")||lower.contains("verified hit")||s.contains("退出")||s.contains("失败")||lower.contains("connected"))return s;
        if(s.startsWith("[SUMMARY]"))return null;
        return null;
    }
    private File createLogSession() throws IOException {
        File root=new File(getFilesDir(),"logs");
        if(!root.isDirectory()&&!root.mkdirs())throw new IOException("Cannot create logs");
        File marker=File.createTempFile("Andromining-"+System.currentTimeMillis()+"-",".session",root);
        if(!marker.delete()||!marker.mkdir())throw new IOException("Cannot create log session");
        return marker;
    }
    private File latestLogSession(){
        File active=logSession;if(active!=null&&active.isDirectory())return active;
        File[] dirs=new File(getFilesDir(),"logs").listFiles(File::isDirectory);
        if(dirs==null||dirs.length==0)return null;
        Arrays.sort(dirs,(a,b)->Long.compare(b.lastModified(),a.lastModified()));
        return dirs[0];
    }
    private void writeLogEvent(File session,String message){
        if(session==null)return;
        try(FileOutputStream out=new FileOutputStream(new File(session,"app.log"),true)){
            out.write((message+" app_timestamp_ms="+System.currentTimeMillis()+"\n").getBytes(StandardCharsets.UTF_8));
        }catch(IOException ex){android.util.Log.e("CPPminer","Persistent event log failed",ex);}
    }
    private void copyLogBytes(File file,OutputStream out,long limit)throws IOException{
        if(!file.isFile())return;
        try(InputStream in=new FileInputStream(file)){
            byte[] buf=new byte[65536];int n;
            while(limit>0&&(n=in.read(buf,0,(int)Math.min((long)buf.length,limit)))!=-1){out.write(buf,0,n);limit-=n;}
        }
    }
    private void writeFullLog(File session,OutputStream out)throws IOException{
        File engine=new File(session,"engine.log"),events=new File(session,"app.log");
        long engineBytes=engine.length(),eventBytes;
        synchronized(logLock){eventBytes=events.length();}
        out.write(("[Andromining] 1.1-preview14 full log snapshot "+session.getName()+"\n--- ENGINE stdout/stderr ---\n").getBytes(StandardCharsets.UTF_8));
        copyLogBytes(engine,out,engineBytes);
        out.write("\n--- APP lifecycle / sensor log (Unix ms) ---\n".getBytes(StandardCharsets.UTF_8));
        copyLogBytes(events,out,eventBytes);
        out.flush();
    }
    private void copyFullLog(){
        File session=latestLogSession();
        if(session==null){Toast.makeText(this,"暂无日志",Toast.LENGTH_SHORT).show();return;}
        long bytes=new File(session,"engine.log").length()+new File(session,"app.log").length();
        if(bytes>384*1024){Toast.makeText(this,"日志较长，请使用导出完整 .log",Toast.LENGTH_LONG).show();return;}
        try(ByteArrayOutputStream out=new ByteArrayOutputStream()){
            writeFullLog(session,out);
            if(out.size()>400*1024){Toast.makeText(this,"日志较长，请导出文件",Toast.LENGTH_LONG).show();return;}
            ClipboardManager c=(ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
            c.setPrimaryClip(ClipData.newPlainText("CPPminer full log",out.toString("UTF-8")));
            Toast.makeText(this,"完整日志已复制",Toast.LENGTH_SHORT).show();
        }catch(IOException|RuntimeException ex){Toast.makeText(this,"复制失败："+ex.getMessage(),Toast.LENGTH_LONG).show();}
    }
    private void exportLog(){
        final File session=latestLogSession();
        if(session==null){Toast.makeText(this,"暂无日志",Toast.LENGTH_SHORT).show();return;}
        final String name=session.getName().replace(".session","")+".log";
        if(Build.VERSION.SDK_INT>=29){
            if(!exportBusy.compareAndSet(false,true))return;
            new Thread(()->{
                android.net.Uri uri=null;
                try{
                    android.content.ContentValues values=new android.content.ContentValues();
                    values.put(android.provider.MediaStore.Downloads.DISPLAY_NAME,name);
                    values.put(android.provider.MediaStore.Downloads.MIME_TYPE,"text/plain");
                    values.put(android.provider.MediaStore.Downloads.RELATIVE_PATH,android.os.Environment.DIRECTORY_DOWNLOADS+"/Andromining");
                    values.put(android.provider.MediaStore.Downloads.IS_PENDING,1);
                    uri=getContentResolver().insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);
                    if(uri==null)throw new IOException("Download insert failed");
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"w")){
                        if(out==null)throw new IOException("Cannot open export");
                        writeFullLog(session,out);
                    }
                    values.clear();values.put(android.provider.MediaStore.Downloads.IS_PENDING,0);
                    getContentResolver().update(uri,values,null,null);
                    ui.post(()->Toast.makeText(this,"已导出至 Download/Andromining/"+name,Toast.LENGTH_LONG).show());
                }catch(Exception ex){
                    if(uri!=null)try{getContentResolver().delete(uri,null,null);}catch(Exception ignored){}
                    ui.post(()->Toast.makeText(this,"导出失败："+ex.getMessage(),Toast.LENGTH_LONG).show());
                }finally{exportBusy.set(false);}
            },"log-export").start();
        }else{
            if(running){Toast.makeText(this,"请停止后再导出",Toast.LENGTH_SHORT).show();return;}
            pendingExportSession=session;
            Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("text/plain");i.putExtra(Intent.EXTRA_TITLE,name);
            try{startActivityForResult(i,EXPORT_LOG_REQUEST);}catch(Exception ex){pendingExportSession=null;Toast.makeText(this,"导出失败："+ex.getMessage(),Toast.LENGTH_LONG).show();}
        }
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==IMPORT_PAYLOAD_REQUEST){
            if(result!=RESULT_OK||data==null||data.getData()==null||running||engineBusy.get()||bridgeUnsafe||(bridge!=null&&bridge.busy())||!importBusy.compareAndSet(false,true))return;
            final android.net.Uri uri=data.getData();
            importPayload.setEnabled(false);syncFab();selectPayload.setEnabled(false);
            new Thread(()->{
                try(InputStream in=getContentResolver().openInputStream(uri)){
                    if(in==null)throw new IOException("无法读取载荷");
                    PayloadStore.Payload p=PayloadStore.install(this,in);
                    ui.post(()->{chosen=p;showPayload();Toast.makeText(this,"已导入 "+p.title(),Toast.LENGTH_LONG).show();});
                }catch(Exception ex){ui.post(()->Toast.makeText(this,"导入失败: "+ex.getMessage(),Toast.LENGTH_LONG).show());}
                finally{importBusy.set(false);ui.post(()->{importPayload.setEnabled(true);selectPayload.setEnabled(true);syncFab();});}
            },"payload-import").start();return;
        }
        if(request!=EXPORT_LOG_REQUEST)return;
        File session=pendingExportSession;pendingExportSession=null;
        if(result!=RESULT_OK||data==null||data.getData()==null||session==null)return;
        try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"w")){
            if(out==null)throw new IOException("Cannot open export");writeFullLog(session,out);
            Toast.makeText(this,"完整日志已导出",Toast.LENGTH_LONG).show();
        }catch(IOException ex){Toast.makeText(this,"导出失败："+ex.getMessage(),Toast.LENGTH_LONG).show();}
    }

    private static android.text.PrecomputedText prepareLog(String display,int mode,String query,android.text.PrecomputedText.Params metrics){
        if(mode==3||!query.isEmpty()){
            StringBuilder filtered=new StringBuilder();
            for(String line:display.split("\\n")){
                if((mode!=3||isIssue(line))&&(query.isEmpty()||line.toLowerCase(Locale.ROOT).contains(query)))filtered.append(line).append('\n');
            }
            display=filtered.toString();
        }
        String[] lines=display.split("\\n");int from=Math.max(0,lines.length-600);
        android.text.SpannableStringBuilder styled=new android.text.SpannableStringBuilder();
        for(int i=from;i<lines.length;i++){
            String line=lines[i];if(line.isEmpty())continue;
            int start=styled.length();String number=Integer.toString(i+1);
            for(int z=number.length();z<4;z++)styled.append('0');
            styled.append(number).append("  ");
            styled.setSpan(new android.text.style.ForegroundColorSpan(0xff72869a),start,styled.length(),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            int body=styled.length();styled.append(line).append('\n');
            int tone=isIssue(line)?0xfff5c681:line.contains("PASS")?0xff96e1ce:(line.startsWith("[RATE")||line.startsWith("吞吐"))?0xffb6c9ef:0xffdce6f1;
            if(tone!=0xffdce6f1)styled.setSpan(new android.text.style.ForegroundColorSpan(tone),body,styled.length(),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        CharSequence result=styled.length()==0?(query.isEmpty()?"暂无日志 · 启动计算后显示实时输出":"未找到匹配的日志"):styled;
        return android.text.PrecomputedText.create(result,metrics);
    }
    private void refreshLog(boolean force){
        if(log==null||isDestroyed())return;
        if(force){++logRenderEpoch;shownRevision=-1;}
        String bench="";
        long revision;
        synchronized(logLock){revision=logRevision;if(!lastBench.isEmpty()){bench=lastBench;lastBench="";}}
        if(diagnostic&&!bench.isEmpty()){
            Matcher m=benchRate.matcher(bench);
            if(m.find()){rate.setText(fmt(Double.parseDouble(m.group(1))*1e9));state.setText("正确性测试通过");details.setText(bench);}
        }
        if(pageId!=3||logPaneAnimating||!logScroll.isShown()||!followLog||logFingerDown||(!force&&logTailLayoutPending)||shownRevision==revision)return;
        if(logRenderBusy){logRenderPending=true;return;}
        final int epoch=logRenderEpoch,mode=logMode;
        final String query=logQuery,previous=renderedRaw;
        final android.text.PrecomputedText.Params metrics=log.getTextMetricsParams();
        final boolean sameConfig=mode==renderedMode&&query.equals(renderedQuery)&&metrics.equals(renderedMetrics);
        logRenderBusy=true;logRenderPending=false;
        new Thread(()->{
            long rev;String source;
            synchronized(logLock){
                rev=logRevision;
                source=(mode==1||mode==3?logTail:mode==2?summaryTail:displayTail).toString();
            }
            final boolean unchanged=sameConfig&&source.equals(previous);
            android.text.PrecomputedText ready=null;
            if(!unchanged)try{ready=prepareLog(source,mode,query,metrics);}
            catch(RuntimeException ex){android.util.Log.w("Andromining","Log precompute failed",ex);}
            final android.text.PrecomputedText result=ready;
            final long targetRevision=rev;
            ui.post(()->{
                logRenderBusy=false;
                boolean retry=logRenderPending;logRenderPending=false;
                if(isDestroyed())return;
                boolean valid=epoch==logRenderEpoch&&pageId==3&&logScroll.isShown()&&followLog&&!logFingerDown&&mode==logMode&&query.equals(logQuery)&&metrics.equals(log.getTextMetricsParams());
                if(valid&&(unchanged||result!=null)){
                    if(!unchanged){
                        log.setText(result);
                        renderedRaw=source;renderedMode=mode;renderedQuery=query;renderedMetrics=metrics;
                        scrollLatestAfterLayout();
                    }
                    shownRevision=targetRevision;
                }else if(epoch!=logRenderEpoch)retry=true;
                if(retry&&pageId==3&&followLog&&!logFingerDown)logScroll.post(()->refreshLog(false));
            });
        },"log-render").start();
    }
    private void resetLog(){
        synchronized(logLock){logTail.setLength(0);summaryTail.setLength(0);displayTail.setLength(0);lastBench="";sessionPasses=sessionSummaries=sessionIssues=0;eventRaw.clear();eventLabels.clear();++logRevision;shownRevision=-1;}
        followLog=true;logFingerDown=false;logTailLayoutPending=false;++logTailGeneration;++logRenderEpoch;renderedRaw=null;renderedMode=-1;renderedMetrics=null;log.setText("");resetMetrics();lastOverviewRevision=-1;
    }
    private void showPayload(){
        PayloadStore.Payload p=chosen;
        String message=p==null?"未选择载荷":p.title()+" · "+p.unit;
        if(p!=null){String error=p.compatibility();if(error!=null)message+="\n"+error;getPreferences(0).edit().putString("payload",p.dir.getName()).apply();}
        else getPreferences(0).edit().remove("payload").apply();
        payloadLabel.setText(p==null?"未选择载荷":p.title()+"\n"+p.m.optString("abi","—")+" · "+p.m.optString("dsp_arch",p.backend)+"\n"+(p.compatibility()==null?"设备兼容 · 启动时校验完整性":p.compatibility()));
        engine.setText(p==null?"—":p.coin);
        String arch=p==null?"":p.m.optString("dsp_arch","");
        sessionBackend.setText(p==null?"—":(p.backend.equalsIgnoreCase("hexagon")?"Hexagon":p.backend)+(arch.isEmpty()?"":" "+arch.toUpperCase(Locale.ROOT)));
        sessionVersion.setText(p==null?"未选择":p.version);
        rate.setText("—");chart.reset();resetMetrics();refreshOverview();
    }
    private String unit(){PayloadStore.Payload p=chosen;return p==null?"":p.unit;}
    private void enableLab(){
        if(labStarting||bridge.enabled()||running||engineBusy.get()||importBusy.get()||ExtremeSession.read(this)!=null)return;
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
            Toast.makeText(this,"请允许通知权限后再次开启调试模式",Toast.LENGTH_LONG).show();
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},7510);return;
        }
        labStarting=true;refreshBridgeUi();
        Intent i=new Intent(this,AutoLabService.class);
        try{
            startForegroundService(i);
            labBound=bindService(i,labConnection,Context.BIND_AUTO_CREATE);
            if(!labBound)throw new IOException("无法绑定调试服务");
        }catch(Exception e){disableLab();Toast.makeText(this,"调试桥启动失败："+e.getMessage(),Toast.LENGTH_LONG).show();}
    }
    private void disableLab(){
        labStarting=false;
        if(labService!=null){labService.disable();labService=null;}
        else if(bridge!=null)bridge.close();
        if(labBound){labBound=false;try{unbindService(labConnection);}catch(IllegalArgumentException ignored){}}
        stopService(new Intent(this,AutoLabService.class));
        if(debugSwitch!=null)setDebugChecked(false);
        refreshBridgeUi();
    }
    private boolean labBackground(){return bridgeTask!=null&&bridge!=null&&bridge.enabled()&&labService!=null;}
    private void setDebugChecked(boolean value){changingDebug=true;debugSwitch.setChecked(value);changingDebug=false;}
    private void refreshBridgeUi(){
        if(debugSwitch==null||bridge==null)return;
        boolean idle=!labStarting&&!running&&!engineBusy.get()&&!importBusy.get()&&!bridge.busy()&&!bridgeUnsafe;
        debugSwitch.setEnabled(idle);debugPair.setVisibility(bridge.enabled()?View.VISIBLE:View.GONE);
        debugStatus.setVisibility(bridgeUnsafe||labStarting||bridge.enabled()?View.VISIBLE:View.GONE);
        debugStatus.setText(bridgeUnsafe?"引擎退出未确认；请重启应用后检查":labStarting?"正在启动后台服务":!bridge.enabled()?"":bridge.busy()?"任务处理中 · "+bridge.activeId():"后台待命 · 支持熄屏 · 协议 1.0");
        if(labService!=null)labService.updateNotification(running,bridge.busy());
    }
    private void acceptBridgeTask(String id,File amp){
        if(isDestroyed()||labService==null||!bridge.enabled()||running||engineBusy.get()||bridgeUnsafe||ExtremeSession.read(this)!=null||!importBusy.compareAndSet(false,true)){
            amp.delete();bridge.fail(id,"APP_BUSY_OR_BRIDGE_DISABLED");if(!isDestroyed())syncFab();return;
        }
        bridgeTask=id;bridge.phase(id,"IMPORTING");importPayload.setEnabled(false);selectPayload.setEnabled(false);syncFab();
        new Thread(()->{
            PayloadStore.Payload result=null;String error=null;
            try(InputStream in=new FileInputStream(amp)){
                result=PayloadStore.install(this,in);
                if(result.compatibility()!=null)throw new IOException(result.compatibility());
                result.verify();
            }catch(Exception e){error=e.toString();}
            finally{amp.delete();}
            final PayloadStore.Payload installed=result;final String failure=error;
            ui.post(()->{
                importBusy.set(false);
                if(failure!=null||isDestroyed()||labService==null||!bridge.enabled()){
                    bridge.fail(id,failure==null?"BRIDGE_DISABLED":failure);bridgeTask=null;
                    if(!isDestroyed()){importPayload.setEnabled(true);selectPayload.setEnabled(true);syncFab();}return;
                }
                chosen=installed;showPayload();bridge.phase(id,"STARTING");begin();
                if(!running){
                    String why=state.getText().toString();
                    if(pool.getError()!=null)why=pool.getError().toString();
                    if(wallet.getError()!=null)why=wallet.getError().toString();
                    if(id.equals(bridgeTask))bridge.fail(id,"START_REJECTED: "+why);bridgeTask=null;importPayload.setEnabled(true);selectPayload.setEnabled(true);syncFab();
                }
            });
        },"autolab-import").start();
    }
    private void setExtremeChecked(boolean value){
        changingExtreme=true;extremeSwitch.setChecked(value);changingExtreme=false;
    }
    private boolean managementBlocked(){
        if(running||engineBusy.get()||importBusy.get()||bridgeUnsafe||(bridge!=null&&bridge.busy())||ExtremeSession.read(this)!=null){
            Toast.makeText(this,"请先停止挖矿或等待当前操作完成",Toast.LENGTH_SHORT).show();return true;
        }
        return false;
    }
    private void openAmpPicker(){
        // Prefer the Android DocumentsUI packages. Direct launch avoids
        // Android 11+ package-visibility false negatives from resolveActivity.
        Intent base=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        for(String pkg:new String[]{"com.google.android.documentsui","com.android.documentsui"}){
            try{startActivityForResult(new Intent(base).setPackage(pkg),IMPORT_PAYLOAD_REQUEST);return;}
            catch(android.content.ActivityNotFoundException|SecurityException ignored){}
        }
        try{startActivityForResult(base,IMPORT_PAYLOAD_REQUEST);return;}
        catch(android.content.ActivityNotFoundException|SecurityException ignored){}
        try{startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),IMPORT_PAYLOAD_REQUEST);}
        catch(android.content.ActivityNotFoundException|SecurityException ex){Toast.makeText(this,"没有可用的系统文件选择器",Toast.LENGTH_LONG).show();}
    }
    private boolean accountEditable(){
        return !running&&!engineBusy.get()&&!importBusy.get()&&!bridgeUnsafe&&(bridge==null||!bridge.busy());
    }
    private void saveAccount(){
        getPreferences(0).edit().putString("pool",pool.getText().toString()).putString("wallet",wallet.getText().toString()).apply();
    }
    private void configActionIcon(MaterialButton b,int icon){
        b.setIconResource(icon);b.setIconSize(dp(20));b.setIconPadding(dp(8));
        b.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);b.setIconTint(ColorStateList.valueOf(0xffc8d5e1));
        b.setMinWidth(0);b.setMinimumWidth(0);b.setPaddingRelative(dp(8),0,dp(8),0);
    }
    // MaterialButton retains its normal pressed ripple, outline and touch
    // target. The success layer is a separate, touch-origin reveal which
    // runs only after ClipboardManager.setPrimaryClip succeeds.
    private final class ClipboardRippleButton extends MaterialButton{
        private final android.graphics.Paint ink=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path clipPath=new android.graphics.Path(),circlePath=new android.graphics.Path();
        private final android.graphics.RectF clipRect=new android.graphics.RectF();
        private final android.graphics.drawable.Drawable checkGlyph;
        private final String normalLabel,successLabel,successDescription;
        private final int normalIcon;
        private android.animation.ValueAnimator feedback;
        private Runnable staticReset;
        private boolean showingSuccess=false,gesture=false,touchReady=false,dispatchingTouchClick=false;
        private int touchEpoch=0;
        private float touchX,touchY,originX=.5f,originY=.5f,reveal=0f,opacity=0f;
        ClipboardRippleButton(String normalLabel,String successLabel,int normalIcon,String successDescription){
            super(MainActivity.this,null,com.google.android.material.R.attr.materialButtonOutlinedStyle);
            this.normalLabel=normalLabel;this.successLabel=successLabel;this.normalIcon=normalIcon;this.successDescription=successDescription;
            android.graphics.drawable.Drawable icon=androidx.appcompat.content.res.AppCompatResources.getDrawable(MainActivity.this,R.drawable.ic_action_check);
            checkGlyph=icon==null?null:icon.mutate();
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent event){
            int action=event.getActionMasked();
            if(action==android.view.MotionEvent.ACTION_DOWN){
                ++touchEpoch;gesture=true;touchReady=false;touchX=event.getX();touchY=event.getY();
            }else if(action==android.view.MotionEvent.ACTION_CANCEL){gesture=false;touchReady=false;}
            else if(action==android.view.MotionEvent.ACTION_UP){
                touchReady=gesture&&event.getX()>=0&&event.getY()>=0&&event.getX()<=getWidth()&&event.getY()<=getHeight();
                gesture=false;
            }
            boolean handled=super.onTouchEvent(event);
            if(action==android.view.MotionEvent.ACTION_UP){
                int epoch=touchEpoch;
                // View may post performClick; clear an unused gesture after it.
                post(()->{if(epoch==touchEpoch)touchReady=false;});
            }
            return handled;
        }
        @Override public boolean performClick(){
            dispatchingTouchClick=touchReady;touchReady=false;
            try{return super.performClick();}finally{dispatchingTouchClick=false;}
        }
        private void cancelFeedback(){
            if(staticReset!=null){ui.removeCallbacks(staticReset);staticReset=null;}
            if(feedback!=null){android.animation.ValueAnimator old=feedback;feedback=null;old.cancel();}
        }
        private void settle(){
            showingSuccess=false;reveal=opacity=0f;
            setText(normalLabel);setIconResource(normalIcon);setContentDescription(null);
            setTextColor(0xffc8d5e1);setIconTint(ColorStateList.valueOf(0xffc8d5e1));invalidate();
        }
        void success(){
            cancelFeedback();
            originX=dispatchingTouchClick&&getWidth()>0?Math.max(0f,Math.min(1f,touchX/getWidth())):.5f;
            originY=dispatchingTouchClick&&getHeight()>0?Math.max(0f,Math.min(1f,touchY/getHeight())):.5f;
            showingSuccess=true;reveal=0f;opacity=1f;
            // Keep the accessibility label and measurement on the actual
            // button; paint both color variants at exactly the same baseline.
            setText(successLabel);setIconResource(R.drawable.ic_action_check);
            setContentDescription(successDescription);
            setTextColor(android.graphics.Color.TRANSPARENT);setIconTint(ColorStateList.valueOf(android.graphics.Color.TRANSPARENT));
            if(!motionEnabled()){
                reveal=1f;invalidate();staticReset=()->{staticReset=null;settle();};ui.postDelayed(staticReset,1000);return;
            }
            android.animation.ValueAnimator animator=android.animation.ValueAnimator.ofFloat(0f,1600f);
            feedback=animator;animator.setDuration(1600);animator.setInterpolator(new android.view.animation.LinearInterpolator());
            animator.addUpdateListener(x->{
                if(feedback!=animator)return;float time=(Float)x.getAnimatedValue();
                reveal=MOTION_ENTER.getInterpolation(Math.min(1f,time/480f));
                opacity=1f-MOTION_STANDARD.getInterpolation(Math.max(0f,Math.min(1f,(time-1000f)/600f)));
                invalidate();
            });
            animator.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator x){
                if(feedback==animator){feedback=null;settle();}
            }});animator.start();
        }
        private void drawSuccessLabel(android.graphics.Canvas canvas,int color){
            ink.set(getPaint());ink.setColor(color);ink.setAlpha(255);ink.setStyle(android.graphics.Paint.Style.FILL);ink.setTextAlign(android.graphics.Paint.Align.LEFT);
            String label=successLabel;float textWidth=ink.measureText(label);
            int iconSize=getIconSize(),gap=getIconPadding();
            float start=(getWidth()-textWidth-iconSize-gap)/2f;
            float baseline=getBaseline();if(baseline<0)baseline=getHeight()/2f-(ink.ascent()+ink.descent())/2f;
            canvas.drawText(label,start+iconSize+gap,baseline,ink);
            if(checkGlyph!=null){
                int left=Math.round(start),top=Math.round((getHeight()-iconSize)/2f);
                checkGlyph.setBounds(left,top,left+iconSize,top+iconSize);checkGlyph.setTint(color);checkGlyph.draw(canvas);
            }
        }
        @Override protected void onDraw(android.graphics.Canvas canvas){
            super.onDraw(canvas);
            if(!showingSuccess)return;
            drawSuccessLabel(canvas,0xffc8d5e1);
            if(reveal<=0f||opacity<=0f)return;
            float w=getWidth(),h=getHeight(),x=w*originX,y=h*originY;
            float radius=(float)Math.hypot(Math.max(x,w-x),Math.max(y,h-y))+dp(2);
            clipRect.set(0,0,w,h);clipPath.reset();clipPath.addRoundRect(clipRect,getCornerRadius(),getCornerRadius(),android.graphics.Path.Direction.CW);
            circlePath.reset();circlePath.addCircle(x,y,radius*reveal,android.graphics.Path.Direction.CW);
            int save=canvas.save();canvas.clipPath(clipPath);canvas.clipPath(circlePath);
            // Fade the whole green layer together, including its dark check
            // and label, rather than darkening glyphs outside the green area.
            int layer=canvas.saveLayerAlpha(0,0,w,h,Math.round(255*opacity));
            canvas.drawColor(0xff96e1ce);drawSuccessLabel(canvas,0xff00382e);
            canvas.restoreToCount(layer);canvas.restoreToCount(save);
        }
        @Override protected void onDetachedFromWindow(){cancelFeedback();settle();super.onDetachedFromWindow();}
    }
    private void showExportFeedback(){if(exportAccountButton!=null)exportAccountButton.success();}
    private void exportAccountClipboard(){
        try{
            JSONObject config=new JSONObject().put("format",ACCOUNT_FORMAT).put("pool",pool.getText().toString()).put("wallet",wallet.getText().toString());
            ClipboardManager clipboard=getSystemService(ClipboardManager.class);
            if(clipboard==null)throw new IllegalStateException("剪贴板不可用");
            ClipData clip=ClipData.newPlainText("Andromining 矿池与账户",config.toString());
            android.os.PersistableBundle extras=new android.os.PersistableBundle();
            extras.putBoolean("android.content.extra.IS_SENSITIVE",true);clip.getDescription().setExtras(extras);
            clipboard.setPrimaryClip(clip);
            showExportFeedback();
        }catch(Exception ex){Toast.makeText(this,"复制配置失败",Toast.LENGTH_SHORT).show();}
    }
    private void importAccountClipboard(){
        if(!accountEditable()){Toast.makeText(this,"请先停止挖矿或等待当前操作完成",Toast.LENGTH_SHORT).show();return;}
        try{
            ClipboardManager clipboard=getSystemService(ClipboardManager.class);
            ClipData clip=clipboard==null?null:clipboard.getPrimaryClip();
            CharSequence raw=clip==null||clip.getItemCount()==0?null:clip.getItemAt(0).getText();
            if(raw==null||raw.length()>16384)throw new IllegalArgumentException("invalid clip");
            JSONObject config=new JSONObject(raw.toString());
            if(!ACCOUNT_FORMAT.equals(config.optString("format"))||!(config.opt("pool") instanceof String)||!(config.opt("wallet") instanceof String))throw new IllegalArgumentException("invalid format");
            final String endpoint=config.getString("pool"),address=config.getString("wallet");
            if(endpoint.length()>4096||address.length()>4096||containsControl(endpoint)||containsControl(address))throw new IllegalArgumentException("invalid values");
            showAnchoredConfirm(importAccountButton,"导入矿池与账户？","确认后覆盖当前配置。",endpoint,address,"导入",()->{
                    if(!accountEditable())return;
                    applyingAccount=true;
                    try{pool.setText(endpoint);wallet.setText(address);}finally{applyingAccount=false;}
                    saveAccount();lastOverviewUi=0;refreshOverview();
                    Toast.makeText(this,"配置已导入",Toast.LENGTH_SHORT).show();
                });
        }catch(Exception ex){Toast.makeText(this,"剪贴板中没有有效的 Andromining 配置",Toast.LENGTH_LONG).show();}
    }
    private static boolean containsControl(String value){
        for(int i=0;i<value.length();i++)if(Character.isISOControl(value.charAt(i)))return true;
        return false;
    }
    private void choosePayload(){
        if(payloadManager!=null||anchoredConfirmOpen||managementBlocked())return;
        hideEditorKeyboard();insetRoot.requestFocus();
        payloadManager=new PayloadManager();payloadManager.show();
    }
    private static float motionClamp(float x){return Math.max(0f,Math.min(1f,x));}
    private static float motionSmooth(float x){x=motionClamp(x);return x*x*(3f-2f*x);}
    private static float motionLerp(float a,float b,float t){return a+(b-a)*t;}
    private android.graphics.RectF modalBounds(FrameLayout overlay,View v){
        int[] o=new int[2],p=new int[2];overlay.getLocationInWindow(o);v.getLocationInWindow(p);
        return new android.graphics.RectF(p[0]-o[0],p[1]-o[1],p[0]-o[0]+v.getWidth(),p[1]-o[1]+v.getHeight());
    }
    private void hideModalAccessibility(java.util.IdentityHashMap<View,Integer> values){
        for(int i=0;i<insetRoot.getChildCount();i++){View v=insetRoot.getChildAt(i);values.put(v,v.getImportantForAccessibility());v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);}
    }
    private void restoreModalAccessibility(java.util.IdentityHashMap<View,Integer> values){
        for(java.util.Map.Entry<View,Integer> e:values.entrySet())e.getKey().setImportantForAccessibility(e.getValue());
    }
    // Capture once per transition, not once per animation frame. The snapshot
    // is only a transient render surface; the real dialog retains its state.
    private android.graphics.Bitmap modalContentSnapshot(View view){
        int width=Math.max(1,view.getWidth()),height=Math.max(1,view.getHeight());
        // Bound the temporary pixel buffer on high-density tablets.
        float scale=(float)Math.min(1.0,Math.sqrt(4000000.0/((double)width*height)));
        int bitmapWidth=Math.max(1,Math.round(width*scale)),bitmapHeight=Math.max(1,Math.round(height*scale));
        android.graphics.Bitmap bitmap=android.graphics.Bitmap.createBitmap(bitmapWidth,bitmapHeight,android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas=new android.graphics.Canvas(bitmap);
        canvas.scale(bitmapWidth/(float)width,bitmapHeight/(float)height);
        float alpha=view.getAlpha();
        android.graphics.drawable.Drawable background=view.getBackground();
        int backgroundAlpha=background==null?255:background.getAlpha();
        // The traveling surface is drawn only once by the morph. Capture
        // foreground content without the original button/dialog background,
        // so an incoming opaque screenshot cannot erase the outgoing label.
        try{
            view.setAlpha(1f);
            if(background!=null)background.setAlpha(0);
            view.draw(canvas);
        }finally{
            if(background!=null)background.setAlpha(backgroundAlpha);
            view.setAlpha(alpha);
        }
        return bitmap;
    }
    private void animateAnchoredModal(FrameLayout overlay,LinearLayout screen,View anchor,boolean enter,Runnable done){
        Runnable finish=()->{
            screen.setClipBounds(null);screen.setAlpha(enter?1f:0f);anchor.setAlpha(enter?0f:1f);
            overlay.setBackgroundColor(enter?0x88000000:android.graphics.Color.TRANSPARENT);done.run();
        };
        if(!motionEnabled()||screen.getWidth()==0||screen.getHeight()==0||!anchor.isShown()){finish.run();return;}
        android.graphics.RectF source=modalBounds(overlay,anchor),dest=modalBounds(overlay,screen);
        android.graphics.Rect visible=new android.graphics.Rect();
        if(!anchor.getGlobalVisibleRect(visible)||visible.height()<dp(24))source.set(dest.centerX()-dp(80),dest.centerY()-dp(24),dest.centerX()+dp(80),dest.centerY()+dp(24));
        final android.graphics.RectF from=source,to=dest;
        final android.graphics.Bitmap anchorBitmap,dialogBitmap;
        try{
            anchorBitmap=modalContentSnapshot(anchor);
            dialogBitmap=modalContentSnapshot(screen);
        }catch(RuntimeException|OutOfMemoryError unavailable){
            finish.run();return;
        }
        final android.graphics.RectF shape=new android.graphics.RectF(),contentBounds=new android.graphics.RectF();
        final float[] progress={enter?0f:1f};
        final android.graphics.Paint surfacePaint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        final android.graphics.Paint bitmapPaint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG|android.graphics.Paint.FILTER_BITMAP_FLAG);
        final android.graphics.Path mask=new android.graphics.Path();
        final android.animation.ArgbEvaluator colors=new android.animation.ArgbEvaluator();
        View morph=new View(this){
            @Override protected void onDraw(android.graphics.Canvas c){
                float p=progress[0];
                float startRadius=anchor instanceof MaterialButton?((MaterialButton)anchor).getCornerRadius():dp(14);
                float radius=motionLerp(startRadius,dp(28),p);
                radius=Math.min(radius,Math.min(shape.width(),shape.height())/2f);
                surfacePaint.setStyle(android.graphics.Paint.Style.FILL);
                surfacePaint.setColor((Integer)colors.evaluate(p,0xff1a2330,0xff202b36));
                c.drawRoundRect(shape,radius,radius,surfacePaint);
                if(anchor instanceof MaterialButton&&p<.65f){
                    MaterialButton button=(MaterialButton)anchor;
                    ColorStateList stroke=button.getStrokeColor();
                    int strokeColor=stroke==null?0xff405163:stroke.getDefaultColor();
                    int strokeWidth=button.getStrokeWidth();
                    if(strokeWidth>0){
                        surfacePaint.setStyle(android.graphics.Paint.Style.STROKE);
                        surfacePaint.setStrokeWidth(strokeWidth);surfacePaint.setColor(strokeColor);
                        surfacePaint.setAlpha(Math.round(android.graphics.Color.alpha(strokeColor)*(1f-motionSmooth(p/.65f))));
                        contentBounds.set(shape);contentBounds.inset(strokeWidth/2f,strokeWidth/2f);
                        float sr=Math.max(0f,radius-strokeWidth/2f);
                        c.drawRoundRect(contentBounds,sr,sr,surfacePaint);
                    }
                }
                int save=c.save();
                mask.reset();mask.addRoundRect(shape,radius,radius,android.graphics.Path.Direction.CW);c.clipPath(mask);
                // A complementary crossfade, not two independently delayed
                // fades. At every point at least one content layer is >=50%.
                // Both travel with the same moving container; never reveal a
                // stationary final-position layout or a blank moving frame.
                float mix=motionSmooth((p-.12f)/.58f);
                if(mix<1f){
                    float w=anchor.getWidth(),h=anchor.getHeight();
                    float scale=Math.min(1f,Math.min(shape.width()/Math.max(1f,w),shape.height()/Math.max(1f,h)));
                    w*=scale;h*=scale;
                    contentBounds.set(shape.centerX()-w/2f,shape.centerY()-h/2f,shape.centerX()+w/2f,shape.centerY()+h/2f);
                    bitmapPaint.setAlpha(Math.round(255*(1f-mix)));
                    c.drawBitmap(anchorBitmap,null,contentBounds,bitmapPaint);
                }
                if(mix>0f){
                    // Uniform scaling from the current width, clipped by the
                    // current height. Pin the header to the moving top edge
                    // so title and frame travel together; reveal the body as
                    // the container grows. This avoids tiny whole-dialog text.
                    float scale=Math.min(1f,shape.width()/Math.max(1f,to.width()));
                    float w=to.width()*scale,h=to.height()*scale;
                    float x=shape.centerX()-w/2f,y=shape.top+Math.max(0f,(shape.height()-h)/2f);
                    contentBounds.set(x,y,x+w,y+h);
                    bitmapPaint.setAlpha(Math.round(255*mix));
                    c.drawBitmap(dialogBitmap,null,contentBounds,bitmapPaint);
                }
                c.restoreToCount(save);
                bitmapPaint.setAlpha(255);
            }
        };
        morph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        // The live view remains laid out but entirely hidden. Showing it
        // with a clip at the destination caused the stationary text artifact.
        screen.setClipBounds(null);screen.setAlpha(0f);anchor.setAlpha(0f);
        overlay.addView(morph,0,new FrameLayout.LayoutParams(-1,-1));
        android.graphics.drawable.ColorDrawable scrim=new android.graphics.drawable.ColorDrawable(0x88000000);overlay.setBackground(scrim);
        android.animation.ValueAnimator animator=android.animation.ValueAnimator.ofFloat(enter?0f:1f,enter?1f:0f);
        animator.setDuration(enter?450:350);
        android.graphics.Path curve=new android.graphics.Path();curve.moveTo(0f,0f);
        curve.cubicTo(.05f,0f,.133333f,.06f,.166666f,.4f);curve.cubicTo(.208333f,.82f,.25f,1f,1f,1f);
        animator.setInterpolator(new android.view.animation.PathInterpolator(curve));
        animator.addUpdateListener(x->{
            float p=(Float)x.getAnimatedValue();progress[0]=p;
            shape.set(motionLerp(from.left,to.left,p),motionLerp(from.top,to.top,p),motionLerp(from.right,to.right,p),motionLerp(from.bottom,to.bottom,p));
            scrim.setAlpha(Math.round(255*motionSmooth(p)));morph.invalidate();
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(android.animation.Animator x){
                overlay.removeView(morph);finish.run();
            }
        });
        animator.setCurrentFraction(0f);animator.start();
    }
    private void showAnchoredConfirm(View anchor,String headingText,String message,String endpoint,String address,String positive,Runnable action){
        if(anchoredConfirmOpen||payloadManager!=null||isDestroyed())return;
        anchoredConfirmOpen=true;hideEditorKeyboard();insetRoot.requestFocus();
        final java.util.IdentityHashMap<View,Integer> accessibility=new java.util.IdentityHashMap<>();
        final FrameLayout overlay=new FrameLayout(this){
            @Override protected void onMeasure(int w,int h){
                int width=View.MeasureSpec.getSize(w),height=View.MeasureSpec.getSize(h);
                if(getChildCount()>0){
                    // The dialog remains the last child even during the morph.
                    View dialog=getChildAt(getChildCount()-1);
                    FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)dialog.getLayoutParams();
                    p.width=Math.max(1,Math.min(dp(440),width-dp(36)));p.topMargin=systemTop;p.bottomMargin=bottomSystemClearance();
                }
                super.onMeasure(w,h);
            }
        };
        overlay.setElevation(dp(32));overlay.setClickable(true);
        LinearLayout dialog=vertical(24);dialog.setBackground(panel(0xff202b36,28));dialog.setClipToOutline(true);dialog.setClickable(true);dialog.setFocusableInTouchMode(true);dialog.setAlpha(0);
        overlay.addView(dialog,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER));
        TextView title=text(headingText,22);title.setTextColor(0xffe2eaf4);title.setTypeface(Typeface.create(UI_FONT,500,false));add(dialog,title,0);
        ScrollView bodyScroll=new ScrollView(this){
            @Override protected void onMeasure(int w,int h){
                int cap=Math.max(dp(80),Math.min(dp(320),insetRoot.getHeight()-systemTop-bottomSystemClearance()-dp(170)));
                int size=View.MeasureSpec.getMode(h)==View.MeasureSpec.UNSPECIFIED?cap:Math.min(cap,View.MeasureSpec.getSize(h));
                super.onMeasure(w,View.MeasureSpec.makeMeasureSpec(size,View.MeasureSpec.AT_MOST));
            }
        };
        LinearLayout body=vertical(0);bodyScroll.addView(body,new ScrollView.LayoutParams(-1,-2));add(dialog,bodyScroll,16);
        if(endpoint!=null&&address!=null){
            LinearLayout values=vertical(12);values.setBackground(panel(0xff18232e,14));add(body,values,0);
            add(values,muted("矿池",12),0);TextView endpointView=text(endpoint.isEmpty()?"（空）":endpoint,14);endpointView.setTextColor(0xffe2eaf4);add(values,endpointView,4);
            add(values,muted("钱包 / 收款地址",12),12);TextView addressView=text(address.isEmpty()?"（空）":address,14);addressView.setTextColor(0xffe2eaf4);add(values,addressView,4);
        }
        TextView detail=text(message,15);detail.setTextColor(0xffb7c6d4);detail.setLineSpacing(dp(3),1f);add(body,detail,endpoint==null?0:12);
        LinearLayout buttons=horizontal();add(dialog,buttons,20);
        MaterialButton cancel=action("取消",true),confirm=action(positive,false);cancel.setCornerRadius(dp(24));confirm.setCornerRadius(dp(24));confirm.setBackgroundTintList(ColorStateList.valueOf(0xff96e1ce));confirm.setTextColor(0xff00382e);
        if(action!=null)buttons.addView(cancel,new LinearLayout.LayoutParams(0,dp(48),1));
        LinearLayout.LayoutParams confirmP=new LinearLayout.LayoutParams(0,dp(48),1);if(action!=null)confirmP.setMarginStart(dp(8));buttons.addView(confirm,confirmP);
        final boolean[] busy={true};final androidx.activity.OnBackPressedCallback[] back={null};
        java.util.function.Consumer<Runnable> dismiss=after->{
            if(busy[0])return;busy[0]=true;cancel.setEnabled(false);confirm.setEnabled(false);
            animateAnchoredModal(overlay,dialog,anchor,false,()->{
                insetRoot.removeView(overlay);restoreModalAccessibility(accessibility);if(back[0]!=null)back[0].remove();anchoredConfirmOpen=false;insetRoot.requestFocus();
                if(after!=null&&!isDestroyed())after.run();
            });
        };
        cancel.setOnClickListener(x->dismiss.accept(null));confirm.setOnClickListener(x->dismiss.accept(action));overlay.setOnClickListener(x->dismiss.accept(null));
        back[0]=new androidx.activity.OnBackPressedCallback(true){@Override public void handleOnBackPressed(){dismiss.accept(null);}};getOnBackPressedDispatcher().addCallback(this,back[0]);
        hideModalAccessibility(accessibility);insetRoot.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
        overlay.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){
            @Override public boolean onPreDraw(){
                if(overlay.getViewTreeObserver().isAlive())overlay.getViewTreeObserver().removeOnPreDrawListener(this);
                overlay.post(()->{if(!isDestroyed())animateAnchoredModal(overlay,dialog,anchor,true,()->{busy[0]=false;dialog.requestFocus();});});
                return true;
            }
        });
    }
    private final class PayloadManager {
        private final ArrayList<PayloadRow> all=new ArrayList<>(),visible=new ArrayList<>();
        private final java.util.HashSet<String> checked=new java.util.HashSet<>();
        private final java.util.IdentityHashMap<View,Integer> accessibility=new java.util.IdentityHashMap<>();
        private FrameLayout overlay;
        private LinearLayout screen,normalFooter,multiFooter;
        private ListView list;
        private TextInputEditText search;
        private TextInputLayout searchBox;
        private TextView title,current,empty;
        private MaterialButton selectAll,deleteSelected;
        private ImageButton close,searchToggle;
        private BaseAdapter adapter;
        private androidx.activity.OnBackPressedCallback back;
        private boolean busy=false,transitioning=false,closing=false,footerInitialized=false,footerMulti=false;
        private int footerEpoch=0;
        private class PayloadRow {
            final File dir;final PayloadStore.Payload payload;final String title,sub,query;
            PayloadRow(File f){
                dir=f;PayloadStore.Payload p=null;
                try{if(!java.nio.file.Files.isSymbolicLink(f.toPath()))p=new PayloadStore.Payload(f);}catch(Exception ignored){}
                payload=p;title=p==null?"损坏或不完整的载荷":p.version;
                String arch=p==null?"":p.m.optString("dsp_arch","");
                sub=p==null?f.getName():p.coin+" · "+p.backend+(arch.isEmpty()?"":" · "+arch)+(p.compatibility()==null?"":" · 不兼容");
                query=(title+" "+sub+" "+f.getName()+" "+(p==null?"":p.id+" "+p.source)).toLowerCase(Locale.ROOT);
            }
        }
        private boolean duplicate(PayloadRow row){
            if(row.payload==null)return false;
            for(PayloadRow r:all)if(r!=row&&r.payload!=null&&r.title.equals(row.title)&&r.sub.equals(row.sub))return true;
            return false;
        }
        private String build(PayloadRow row){String src=row.payload.source;return src.substring(0,Math.min(12,src.length()));}
        private ImageButton iconButton(int icon,String label){
            ImageButton b=new androidx.appcompat.widget.AppCompatImageButton(MainActivity.this);
            b.setImageResource(icon);b.setImageTintList(ColorStateList.valueOf(0xffaab8ca));b.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            b.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x26ffffff),null,panel(0xffffffff,24)));
            b.setContentDescription(label);b.setTooltipText(label);return b;
        }
        void show(){
            // A modal overlay in one coordinate system with an explicit reversible
            // Material-style shared container geometry animation.
            overlay=new FrameLayout(MainActivity.this){
                @Override protected void onMeasure(int w,int h){
                    int width=android.view.View.MeasureSpec.getSize(w),height=android.view.View.MeasureSpec.getSize(h);
                    if(screen!=null){
                        FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)screen.getLayoutParams();
                        int safe=Math.max(0,height-systemTop-bottomSystemClearance());
                        p.width=Math.max(1,Math.min(dp(560),width-dp(36)));
                        p.height=Math.max(1,Math.min(dp(640),Math.round(safe*.78f)));
                        p.topMargin=systemTop;p.bottomMargin=bottomSystemClearance();
                    }
                    super.onMeasure(w,h);
                }
            };
            overlay.setElevation(dp(32));overlay.setClickable(true);overlay.setOnClickListener(x->backAction());
            screen=vertical(12);screen.setBackground(panel(0xff202b36,28));screen.setClipToOutline(true);screen.setClickable(true);screen.setFocusableInTouchMode(true);
            screen.setAlpha(0);overlay.addView(screen,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
            LinearLayout top=horizontal();top.setPadding(dp(8),dp(4),0,dp(4));add(screen,top,0);
            title=text("管理载荷",22);title.setTypeface(Typeface.create(UI_FONT,500,false));title.setTextColor(0xffe2eaf4);top.addView(title,new LinearLayout.LayoutParams(0,-2,1));
            searchToggle=iconButton(R.drawable.ic_search_log,"搜索载荷");top.addView(searchToggle,new LinearLayout.LayoutParams(dp(48),dp(48)));
            close=iconButton(R.drawable.ic_close_menu,"关闭");top.addView(close,new LinearLayout.LayoutParams(dp(48),dp(48)));close.setOnClickListener(x->backAction());
            searchBox=new TextInputLayout(MainActivity.this,null,com.google.android.material.R.attr.textInputOutlinedStyle);
            searchBox.setHint("搜索载荷");searchBox.setBoxCornerRadii(dp(16),dp(16),dp(16),dp(16));
            search=new TextInputEditText(searchBox.getContext());search.setSingleLine(true);search.setTextSize(14);search.setTextColor(0xffe2eaf4);searchBox.addView(search);add(screen,searchBox,0);searchBox.setVisibility(View.GONE);
            searchToggle.setOnClickListener(x->{if(busy||transitioning)return;if(searchBox.getVisibility()==View.VISIBLE){hideEditorKeyboard();search.setText("");searchBox.setVisibility(View.GONE);screen.requestFocus();}else{searchBox.setVisibility(View.VISIBLE);search.requestFocus();InputMethodManager imm=getSystemService(InputMethodManager.class);if(imm!=null)imm.showSoftInput(search,InputMethodManager.SHOW_IMPLICIT);}});
            // Outline clipping is applied by the hardware renderer, but
            // View.draw(Canvas(bitmap)) used by the modal morph is software.
            // Clip the list's children explicitly in that path as well, so
            // opaque selected rows cannot square off the 16dp inner corners.
            FrameLayout area=new FrameLayout(MainActivity.this){
                private final android.graphics.Path roundedClip=new android.graphics.Path();
                @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
                    super.onSizeChanged(w,h,oldW,oldH);
                    roundedClip.reset();
                    float radius=Math.min(dp(16),Math.min(w,h)/2f);
                    roundedClip.addRoundRect(0f,0f,w,h,radius,radius,android.graphics.Path.Direction.CW);
                }
                @Override protected void dispatchDraw(android.graphics.Canvas canvas){
                    if(canvas.isHardwareAccelerated()){super.dispatchDraw(canvas);return;}
                    int save=canvas.save();
                    try{canvas.clipPath(roundedClip);super.dispatchDraw(canvas);}
                    finally{canvas.restoreToCount(save);}
                }
            };
            area.setBackground(panel(0xff18232e,16));area.setClipToOutline(true);screen.addView(area,new LinearLayout.LayoutParams(-1,0,1));
            list=new ListView(MainActivity.this);list.setDivider(new android.graphics.drawable.ColorDrawable(0xff30404e));list.setDividerHeight(dp(1));list.setSelector(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            area.addView(list,new FrameLayout.LayoutParams(-1,-1));empty=muted("暂无已安装载荷",14);empty.setGravity(Gravity.CENTER);area.addView(empty,new FrameLayout.LayoutParams(-1,-1));list.setEmptyView(empty);
            adapter=new BaseAdapter(){
                @Override public int getCount(){return visible.size();}
                @Override public Object getItem(int i){return visible.get(i);}
                @Override public long getItemId(int i){return i;}
                @Override public View getView(int i,View recycled,android.view.ViewGroup parent){
                    PayloadRow row=visible.get(i);String key=row.dir.getName();
                    boolean active=chosen!=null&&chosen.dir.getName().equals(key),selected=checked.contains(key);
                    LinearLayout inner=horizontal();inner.setMinimumHeight(dp(64));inner.setPadding(dp(14),dp(6),dp(4),dp(6));
                    inner.setTag(key);inner.setBackgroundColor((checked.isEmpty()?active:selected)?0xff284b46:0xff18232e);
                    LinearLayout label=vertical(0);inner.addView(label,new LinearLayout.LayoutParams(0,-2,1));
                    TextView name=text(row.title,16);name.setTypeface(Typeface.create(UI_FONT,500,false));name.setTextColor((checked.isEmpty()?active:selected)?0xffb4f0df:0xffe2eaf4);add(label,name,0);
                    TextView sub=muted(row.sub+(duplicate(row)?" · "+build(row):""),12);sub.setMaxLines(2);sub.setEllipsize(android.text.TextUtils.TruncateAt.END);add(label,sub,3);
                    label.setMinimumHeight(dp(48));label.setGravity(Gravity.CENTER_VERTICAL);
                    label.setOnClickListener(x->{
                        if(busy||transitioning)return;
                        if(!checked.isEmpty()){toggle(key);return;}
                        if(managementBlocked())return;
                        if(row.payload==null||row.payload.compatibility()!=null||!row.dir.isDirectory()){Toast.makeText(MainActivity.this,"此载荷不可用",Toast.LENGTH_SHORT).show();return;}
                        chosen=row.payload;showPayload();dismiss();
                    });
                    com.google.android.material.checkbox.MaterialCheckBox check=new com.google.android.material.checkbox.MaterialCheckBox(MainActivity.this);
                    check.setButtonTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{0xff96e1ce,0xff8497a8}));
                    check.setChecked(selected);check.setContentDescription("勾选删除 "+row.title+(duplicate(row)?" "+build(row):""));check.setEnabled(!busy);
                    inner.addView(check,new LinearLayout.LayoutParams(dp(48),dp(48)));
                    check.setOnClickListener(x->{if(!busy&&!transitioning)toggle(key);else check.setChecked(checked.contains(key));});
                    return inner;
                }
            };list.setAdapter(adapter);
            View line=new View(MainActivity.this);line.setBackgroundColor(0xff354653);LinearLayout.LayoutParams lineP=new LinearLayout.LayoutParams(-1,dp(1));lineP.topMargin=dp(10);screen.addView(line,lineP);
            FrameLayout footerSlot=new FrameLayout(MainActivity.this);footerSlot.setMeasureAllChildren(true);add(screen,footerSlot,0);
            normalFooter=vertical(8);footerSlot.addView(normalFooter,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER_VERTICAL));add(normalFooter,muted("已选择的载荷",12),0);
            current=text("未选择载荷",16);current.setTextColor(0xffb4f0df);add(normalFooter,current,4);
            multiFooter=horizontal();multiFooter.setPadding(dp(4),dp(8),dp(4),dp(8));footerSlot.addView(multiFooter,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER_VERTICAL));
            selectAll=action("全选",true);selectAll.setCornerRadius(dp(24));multiFooter.addView(selectAll,new LinearLayout.LayoutParams(0,dp(48),1));
            deleteSelected=action("删除",false);deleteSelected.setCornerRadius(dp(24));deleteSelected.setBackgroundTintList(ColorStateList.valueOf(0xffffb4ab));deleteSelected.setTextColor(0xff690005);
            LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,dp(48),1);bp.setMarginStart(dp(8));multiFooter.addView(deleteSelected,bp);
            selectAll.setOnClickListener(x->{if(busy||transitioning)return;if(checked.size()==all.size())checked.clear();else for(PayloadRow r:all)checked.add(r.dir.getName());refreshSelection();});
            deleteSelected.setOnClickListener(x->confirm());
            search.addTextChangedListener(new android.text.TextWatcher(){
                public void beforeTextChanged(CharSequence t,int st,int count,int after){}
                public void onTextChanged(CharSequence t,int st,int before,int count){filter();}
                public void afterTextChanged(android.text.Editable e){}
            });
            reload();
            for(int i=0;i<insetRoot.getChildCount();i++){View child=insetRoot.getChildAt(i);accessibility.put(child,child.getImportantForAccessibility());child.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);}
            insetRoot.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
            back=new androidx.activity.OnBackPressedCallback(true){@Override public void handleOnBackPressed(){backAction();}};getOnBackPressedDispatcher().addCallback(MainActivity.this,back);
            transitioning=true;
            // Wait for the popup to have its actual measured size before
            // capturing the two containers, including the current-row scroll.
            overlay.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){
                public boolean onPreDraw(){
                    if(overlay.getViewTreeObserver().isAlive())overlay.getViewTreeObserver().removeOnPreDrawListener(this);
                    if(payloadManager!=PayloadManager.this||isDestroyed())return true;
                    screen.requestFocus();for(int i=0;i<visible.size();i++)if(chosen!=null&&chosen.dir.equals(visible.get(i).dir)){list.setSelection(Math.max(0,i-1));break;}
                    overlay.post(()->{if(payloadManager==PayloadManager.this&&!isDestroyed())transform(true);});
                    return true;
                }
            });
        }
        private void transform(boolean enter){
            animateAnchoredModal(overlay,screen,selectPayload,enter,()->finishTransform(enter));
        }
        private void finishTransform(boolean enter){
            if(payloadManager!=this||!transitioning)return;
            transitioning=false;
            if(enter){updateActions();}
            else{insetRoot.removeView(overlay);restoreModalAccessibility(accessibility);if(back!=null)back.remove();payloadManager=null;insetRoot.requestFocus();}
        }
        private void backAction(){
            if(busy||transitioning)return;
            if(!checked.isEmpty()){checked.clear();refreshSelection();}else dismiss();
        }
        private void dismiss(){
            if(busy||transitioning||closing)return;closing=true;transitioning=true;hideEditorKeyboard();transform(false);
        }
        private void toggle(String key){if(!checked.add(key))checked.remove(key);refreshSelection();}
        private void refreshSelection(){
            // Keep each attached MaterialCheckBox instance alive. Native state
            // drawable transitions animate the check mark rather than rebinding rows.
            for(int i=0;i<list.getChildCount();i++){
                View child=list.getChildAt(i);if(!(child instanceof LinearLayout)||!(child.getTag() instanceof String))continue;
                LinearLayout row=(LinearLayout)child;String key=(String)row.getTag();boolean selected=checked.contains(key);
                boolean highlight=checked.isEmpty()?chosen!=null&&chosen.dir.getName().equals(key):selected;
                row.setBackgroundColor(highlight?0xff284b46:0xff18232e);
                TextView label=(TextView)((LinearLayout)row.getChildAt(0)).getChildAt(0);label.setTextColor(highlight?0xffb4f0df:0xffe2eaf4);
                com.google.android.material.checkbox.MaterialCheckBox check=(com.google.android.material.checkbox.MaterialCheckBox)row.getChildAt(1);
                if(check.isChecked()!=selected)check.setChecked(selected);
            }
            updateActions();
        }
        private void reload(){
            all.clear();java.util.HashSet<String> existing=new java.util.HashSet<>();
            for(File f:PayloadStore.installedDirs(MainActivity.this)){all.add(new PayloadRow(f));existing.add(f.getName());}
            all.sort((a,b)->{
                if(a.payload==null||b.payload==null){if(a.payload!=b.payload)return a.payload==null?1:-1;return NaturalOrder.compare(a.dir.getName(),b.dir.getName());}
                int group=NaturalOrder.compare(a.payload.id,b.payload.id);if(group!=0)return group;
                int version=NaturalOrder.compare(a.payload.version,b.payload.version);return version!=0?version:NaturalOrder.compare(a.dir.getName(),b.dir.getName());
            });
            checked.retainAll(existing);filter();
        }
        private void filter(){
            String q=search.getText()==null?"":search.getText().toString().trim().toLowerCase(Locale.ROOT);
            visible.clear();for(PayloadRow r:all)if(r.query.contains(q))visible.add(r);
            empty.setText(all.isEmpty()?"暂无已安装载荷":"没有匹配的载荷");adapter.notifyDataSetChanged();updateActions();
        }
        private void switchFooter(boolean multi){
            if(footerInitialized&&footerMulti==multi)return;
            boolean animate=footerInitialized&&motionEnabled()&&!transitioning&&screen.isShown();
            footerInitialized=true;footerMulti=multi;
            int epoch=++footerEpoch;View incoming=multi?multiFooter:normalFooter,outgoing=multi?normalFooter:multiFooter;
            incoming.animate().cancel();outgoing.animate().cancel();incoming.animate().setStartDelay(0);outgoing.animate().setStartDelay(0);
            incoming.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);outgoing.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            if(!animate){incoming.setAlpha(1);incoming.setTranslationY(0);incoming.setVisibility(View.VISIBLE);outgoing.setVisibility(View.INVISIBLE);outgoing.setAlpha(0);outgoing.setTranslationY(0);return;}
            incoming.setAlpha(0);incoming.setTranslationY(dp(6));incoming.setVisibility(View.VISIBLE);
            outgoing.animate().alpha(0).translationY(-dp(4)).setDuration(100).setInterpolator(MOTION_EXIT).withEndAction(()->{if(epoch==footerEpoch){outgoing.setVisibility(View.INVISIBLE);outgoing.setTranslationY(0);}}).start();
            incoming.animate().alpha(1).translationY(0).setStartDelay(65).setDuration(190).setInterpolator(MOTION_ENTER).withEndAction(()->{if(epoch==footerEpoch)incoming.animate().setStartDelay(0);}).start();
        }
        private void updateActions(){
            boolean multi=!checked.isEmpty();
            title.setText(busy?"正在删除…":multi?"已选择 "+checked.size()+" 项":"管理载荷");
            switchFooter(multi);
            String value=chosen==null?"未选择载荷":chosen.version;
            if(chosen!=null)for(PayloadRow r:all)if(r.dir.equals(chosen.dir)&&duplicate(r)){value+=" · "+build(r);break;}
            current.setText(value);
            selectAll.setText(checked.size()==all.size()?"取消全选":"全选");deleteSelected.setText("删除 ("+checked.size()+")");
            selectAll.setEnabled(!busy&&multi);deleteSelected.setEnabled(!busy&&multi);close.setEnabled(!busy);searchToggle.setEnabled(!busy);search.setEnabled(!busy);
            close.setContentDescription(multi?"退出多选":"关闭");close.setTooltipText(multi?"退出多选":"关闭");
        }
        private void confirm(){
            if(busy||transitioning||managementBlocked())return;
            ArrayList<File> targets=new ArrayList<>();for(PayloadRow r:all)if(checked.contains(r.dir.getName()))targets.add(r.dir);
            if(targets.isEmpty())return;
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(MainActivity.this)
                .setTitle("删除载荷？").setMessage("将删除 "+targets.size()+" 个已安装载荷"+(targets.size()==all.size()?"（全部）":"")+"。原始 AMP 和运行日志不受影响。")
                .setNegativeButton("取消",null).setPositiveButton("删除",(x,y)->perform(targets)).show();
        }
        private void perform(ArrayList<File> targets){
            if(busy||transitioning||managementBlocked()||!importBusy.compareAndSet(false,true))return;
            busy=true;deletingPayloads=true;importPayload.setEnabled(false);selectPayload.setEnabled(false);syncFab();updateActions();adapter.notifyDataSetChanged();
            new Thread(()->{
                ArrayList<String> failures=new ArrayList<>();int removed=0;
                for(File f:targets){
                    try{PayloadStore.deleteInstalled(MainActivity.this,f);removed++;}
                    catch(Exception ex){if(!f.exists()&&!java.nio.file.Files.isSymbolicLink(f.toPath()))removed++;failures.add(f.getName()+"： "+ex.getMessage());}
                }
                try{PayloadStore.cleanTrash(MainActivity.this);}catch(Exception ex){failures.add("残留清理："+ex.getMessage());}
                final int count=removed;
                ui.post(()->{
                    if(chosen!=null&&!chosen.dir.isDirectory())chosen=null;
                    deletingPayloads=false;importBusy.set(false);busy=false;
                    if(isDestroyed())return;
                    showPayload();importPayload.setEnabled(!running&&!engineBusy.get());selectPayload.setEnabled(!running&&!engineBusy.get());syncFab();
                    if(payloadManager==this){checked.clear();reload();}
                    if(failures.isEmpty())Toast.makeText(MainActivity.this,"已删除 "+count+" 个载荷",Toast.LENGTH_SHORT).show();
                    else new com.google.android.material.dialog.MaterialAlertDialogBuilder(MainActivity.this).setTitle("已移除 "+count+" / "+targets.size()+" 个载荷").setMessage(android.text.TextUtils.join("\n",failures)).setPositiveButton("关闭",null).show();
                });
            },"payload-delete").start();
        }
    }
    private void restoreExtreme(){
        if(running||engineBusy.get())return;
        ExtremeSession s=ExtremeSession.read(this);if(s==null)return;
        try{
            PayloadStore.Payload p=new PayloadStore.Payload(s.payloadDir(this));
            File session=s.logDir(this);
            if(!session.isDirectory())throw new IOException("后台日志目录无效");
            chosen=p;showPayload();logSession=session;port=s.port;extremeMode=true;setExtremeChecked(true);
            runExtreme=true;extremeToken=s.token;
            resetLog();chart.reset();details.setText("重新连接后台引擎");
            running=true;engineBusy.set(true);int run=++generation;
            syncFab();pool.setEnabled(false);wallet.setEnabled(false);
            importPayload.setEnabled(false);selectPayload.setEnabled(false);extremeSwitch.setEnabled(false);
            updateMiningScreen();
            launchObserver(p,"","",port,run,session,true,true,s.token);
        }catch(Exception ex){
            // Do not permit a stale/invalid descriptor to start another engine.
            stopService(new Intent(this,DspService.class));ExtremeSession.clear(this,s.token);
            state.setText("后台会话无法恢复："+ex.getMessage());
        }
    }
    private void launchObserver(PayloadStore.Payload p,String endpoint,String address,int api,int run,File session,boolean attach,boolean resume,String token){
        final String task=bridgeTask;
        new Thread(()->{
            int rc=-1;String reason="引擎已退出";
            try{
                if(attach&&task!=null)bridgeWriterSafe=false;
                if(!attach)p.verify();
                if(current(run))rc=runNativeService(p,endpoint,address,api,run,session,attach,resume,token);
                reason="引擎已退出，代码 "+rc;
                postLog(run,"载荷引擎退出: "+rc);
            }catch(Exception e){reason="载荷启动失败: "+e.getMessage();postLog(run,"载荷失败: "+e);}
            final int result=rc;final String terminal=reason;
            ui.post(()->{
                if(current(run))halt(terminal);
                final String ended=bridgeStopReason.isEmpty()?terminal:bridgeStopReason;
                if(task==null){engineBusy.set(false);if(!isDestroyed()&&!running){syncFab();importPayload.setEnabled(true);selectPayload.setEnabled(true);extremeSwitch.setEnabled(true);}return;}
                bridge.phase(task,"FINALIZING");
                final boolean sealed=bridgeWriterSafe;
                if(!sealed)bridgeUnsafe=true;
                new Thread(()->{
                    bridge.finish(task,result,ended,sealed,out->writeFullLog(session,out));
                    ui.post(()->{
                        bridgeTask=null;engineBusy.set(false);
                        if(!isDestroyed()){syncFab();importPayload.setEnabled(!bridgeUnsafe);selectPayload.setEnabled(!bridgeUnsafe);extremeSwitch.setEnabled(!bridgeUnsafe);}
                    });
                },"autolab-finalize").start();
            });
        },"payload-engine").start();
        ui.removeCallbacks(ticker);ui.post(ticker);ui.removeCallbacks(logRefresh);ui.post(logRefresh);
    }
    private void begin() {
        if(running||engineBusy.get()||importBusy.get()||bridgeUnsafe||(bridge!=null&&bridge.busy()&&bridgeTask==null))return;
        if(ExtremeSession.read(this)!=null){restoreExtreme();return;}
        if(extremeMode&&bridgeTask==null&&!(bridge!=null&&bridge.enabled())&&Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
            state.setText("极限模式需要通知权限，以保留通知栏停止入口");
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},7502);return;
        }
        final PayloadStore.Payload p=chosen;
        if(p==null){state.setText("请先导入并选择 .amp 载荷");return;}
        String error=p.compatibility();if(error!=null){state.setText(error);return;}
        PowerManager pm=getSystemService(PowerManager.class);
        Intent battery=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if((Build.VERSION.SDK_INT>=29&&pm!=null&&pm.getCurrentThermalStatus()>=PowerManager.THERMAL_STATUS_SEVERE)||(battery!=null&&battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-1)>=450)){state.setText("设备温度过高，暂不启动");return;}
        final String rawEndpoint=pool.getText().toString().trim(),address=wallet.getText().toString().trim();
        final String scheme=p.m.optString("pool_default_scheme","cppminer".equals(p.miner)?"stratum+tcp":"");
        final String endpoint=!rawEndpoint.isEmpty()&&!rawEndpoint.contains("://")&&!scheme.isEmpty()?scheme+"://"+rawEndpoint:rawEndpoint;
        if("stratum+tcp".equals(scheme)&&!endpoint.isEmpty()){
            try{URI uri=new URI(endpoint);if(uri.getHost()==null||uri.getPort()<1||uri.getPort()>65535||uri.getUserInfo()!=null)throw new IllegalArgumentException();}
            catch(Exception e){pool.setError("请检查矿池地址和端口");return;}
        }
        if(endpoint.isEmpty()||address.isEmpty()){state.setText("请输入矿池和钱包地址");return;}
        if(!p.walletPattern.isEmpty()&&!address.matches(p.walletPattern)){wallet.setError("钱包地址与载荷要求不匹配");return;}
        try(ServerSocket sock=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"))){port=sock.getLocalPort();}
        catch(IOException e){state.setText("统计端口分配失败");return;}
        // Editors persist their exact input as it changes; normalization is runtime-only.
        nativeRateExpected=false;lastRateReceived=0;rateEpoch=-1;rateSeq=0;nativeRateSpan=0;nativeRateGapMs=0;
        final File session;
        try{session=createLogSession();logSession=session;writeLogEvent(session,"[APP] Andromining 1.1-preview14 START payload="+p.title()+" source="+p.source);}
        catch(IOException ex){state.setText("无法创建持久日志："+ex.getMessage());return;}
        if(bridge!=null&&bridge.enabled()&&bridgeTask==null){bridgeTask=bridge.claimManual();if(bridgeTask==null){state.setText("调试桥有待处理任务，请稍后重试");return;}}
        if(bridgeTask!=null){bridge.session(bridgeTask,session.getName());bridgeWriterSafe=true;bridgeStopReason="";}
        resetLog();chart.reset();rate.setText("—");details.setText("等待统计数据");
        // AutoLab already owns a user-started foreground service. Use the existing bound DSP path,
        // even when the extreme toggle is on; never start another FGS from a locked screen.
        runExtreme=extremeMode&&bridgeTask==null;extremeToken="";
        if(runExtreme){
            ExtremeSession s=ExtremeSession.create(p,session,port);
            try{
                s.save(this);extremeToken=s.token;
                Intent bg=new Intent(this,DspService.class).setAction(ExtremeSession.START)
                    .putExtra("token",s.token).putExtra("args",p.args(endpoint,address,port));
                startForegroundService(bg);
            }catch(Exception ex){ExtremeSession.clear(this,s.token);runExtreme=false;extremeToken="";state.setText("极限模式启动失败："+ex.getMessage());if(bridgeTask!=null){bridge.fail(bridgeTask,state.getText().toString());bridgeTask=null;}return;}
        }
        running=true;engineBusy.set(true);int run=++generation;if(bridgeTask!=null)bridge.phase(bridgeTask,"RUNNING");syncFab();pool.setEnabled(false);wallet.setEnabled(false);importPayload.setEnabled(false);selectPayload.setEnabled(false);extremeSwitch.setEnabled(false);
        updateMiningScreen();state.setText("检测载荷…");
        if(labBackground()&&!monitorVisible){ui.removeCallbacks(monitorTick);ui.post(monitorTick);}
        launchObserver(p,endpoint,address,port,run,session,runExtreme,false,extremeToken);
    }
    private boolean current(int run) { return running && run==generation; }
    private void postLog(int run,String message){postLog(run,message,true);}
    private void postLog(int run,String message,boolean persist){
        if(persist)synchronized(logLock){if(current(run))writeLogEvent(logSession,message);}
        if(message.startsWith("[RATE512]")){if(current(run)){acceptRate(run,attemptId,message);synchronized(logLock){if(current(run)){addBounded(logTail,message,LOG_LIMIT);++logRevision;}}}return;}
        synchronized(logLock){
            if(!current(run))return;
            addBounded(logTail,message,LOG_LIMIT);
            if(isSummary(message))addBounded(summaryTail,message,SUMMARY_LIMIT);
            indexLogLocked(message);
            String shortLine=compactLine(message);
            if(shortLine!=null)addBounded(displayTail,shortLine,DISPLAY_LIMIT);
            if(message.contains("PASS")&&message.contains("GMAC/s"))lastBench=message;
            ++logRevision;
        }
    }
    private int runNativeService(PayloadStore.Payload p,String endpoint,String address,int api,int run,File session,boolean attach,boolean resume,String token) throws Exception {
        final long epoch=++attemptId;final String selected=p.backend;backend=selected;nativeRateExpected=p.nativeRate;
        ui.post(()->{if(current(run)&&epoch==attemptId){lastRateReceived=0;rateEpoch=-1;nativeRateSpan=0;nativeRateGapMs=0;chart.reset();chart.setNativeMode(nativeRateExpected);rate.setText("—");details.setText("等待计算数据");state.setText("启动 "+p.title()+"…");}});
        File logfile=new File(session,"engine.log");
        if(!logfile.isFile()&&!logfile.createNewFile())throw new IOException("Engine log unavailable");
        final String[] args=attach?null:p.args(endpoint,address,api);
        final boolean tracked=bridgeTask!=null;
        CountDownLatch writerDied=new CountDownLatch(1);
        java.util.concurrent.atomic.AtomicReference<IBinder> writer=new java.util.concurrent.atomic.AtomicReference<>();
        AtomicBoolean nativeFinished=new AtomicBoolean(false),requestSent=new AtomicBoolean(false);
        if(tracked)bridgeWriterSafe=false;
        CountDownLatch done=new CountDownLatch(1);AtomicInteger exit=new AtomicInteger(-1);
        java.util.concurrent.atomic.AtomicReference<String> failure=new java.util.concurrent.atomic.AtomicReference<>("");
        Messenger response=new Messenger(new Handler(Looper.getMainLooper()){
            @Override public void handleMessage(Message msg){if(msg.what==GpuService.FINISHED){nativeFinished.set(true);exit.set(msg.arg1);failure.set(msg.getData().getString("error",""));done.countDown();}}
        });
        ServiceConnection conn=new ServiceConnection(){
            @Override public void onServiceConnected(ComponentName n,IBinder b){
                if(tracked){writer.set(b);try{b.linkToDeath(()->writerDied.countDown(),0);}catch(RemoteException e){writerDied.countDown();}}
                if(!current(run)){done.countDown();return;}
                try{
                    Message req=Message.obtain(null,attach?GpuService.ATTACH:GpuService.START);Bundle payload=new Bundle();
                    if(attach)payload.putString("token",token);
                    else{payload.putStringArray("args",args);payload.putString("log",logfile.getAbsolutePath());payload.putString("payloadDir",p.dir.getAbsolutePath());}
                    req.setData(payload);req.replyTo=response;
                    requestSent.set(true);new Messenger(b).send(req);
                }catch(RemoteException e){failure.set("SERVICE_RPC: "+e);postLog(run,e.toString());done.countDown();}
            }
            @Override public void onServiceDisconnected(ComponentName n){failure.compareAndSet("","SERVICE_DIED: 原生进程异常退出，请查看最后一行日志");postLog(run,"载荷服务进程退出");done.countDown();}
            @Override public void onBindingDied(ComponentName n){failure.compareAndSet("","BINDING_DIED");done.countDown();}
            @Override public void onNullBinding(ComponentName n){failure.compareAndSet("","NULL_BINDING");done.countDown();}
        };
        boolean bound=bindService(new Intent(this,DspService.class),conn,Context.BIND_AUTO_CREATE);
        if(!bound){if(tracked&&!attach)bridgeWriterSafe=true;throw new IOException("SERVICE_BIND_FAILED");}
        final boolean bench=false;
        long deadline=android.os.SystemClock.elapsedRealtime()+240000,lastOutput=android.os.SystemClock.elapsedRealtime();boolean ready=false;
        try(RandomAccessFile logReader=new RandomAccessFile(logfile,"r")){
            if(resume)logReader.seek(logReader.length());
            while(current(run)){
                String line;while(true){long pos=logReader.getFilePointer();line=logReader.readLine();if(line==null)break;
                    if(done.getCount()!=0&&logReader.getFilePointer()==logReader.length()&&logReader.length()>0){long end=logReader.getFilePointer();logReader.seek(end-1);int ch=logReader.read();if(ch!=10&&ch!=13){logReader.seek(pos);break;}}
                    lastOutput=android.os.SystemClock.elapsedRealtime();postLog(run,new String(line.getBytes(StandardCharsets.ISO_8859_1),StandardCharsets.UTF_8),false);}
                if(done.getCount()==0)break;
                if(bench){if(android.os.SystemClock.elapsedRealtime()-lastOutput>180000){postLog(run,"[WATCHDOG] DSP benchmark no output for 180 seconds; last RPC or CPU reference may be stalled");return -90;}}
                else if(!ready){
                    try{JSONObject j=summary(api);JSONArray ds=j.optJSONArray("devices");ready=p.miner.equals(j.optString("miner"))&&selected.equals(j.optString("backend"))&&ds!=null&&ds.length()>0;}catch(Exception ignored){}
                    if(!ready&&android.os.SystemClock.elapsedRealtime()>deadline){postLog(run,"载荷 JNI 初始化超时");failure.set("STARTUP_TIMEOUT");break;}
                }
                done.await(nativeRateExpected?50:300,TimeUnit.MILLISECONDS);
            }
            if(current(run)&&!failure.get().isEmpty())throw new IOException(failure.get());
            return exit.get();
        }finally{
            // A forced stop may kill the service without FINISHED. Wait for binder death
            // before reading the final on-disk log. A natural non-extreme return is also safe.
            if(tracked&&attach&&!nativeFinished.get())stopService(new Intent(this,DspService.class));
            try{unbindService(conn);}catch(IllegalArgumentException ignored){}
            if(tracked){
                IBinder b=writer.get();
                if(!attach&&nativeFinished.get())bridgeWriterSafe=true;
                else if(!attach&&!requestSent.get())bridgeWriterSafe=true;
                else if(b!=null){try{bridgeWriterSafe=!b.isBinderAlive()||writerDied.await(12,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}}
                // If a writer cannot be confirmed closed, return a marked partial log and block new launches.
            }
        }
    }
    private JSONObject summary(int api) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL("http://127.0.0.1:"+api+"/summary").openConnection(java.net.Proxy.NO_PROXY);
        c.setConnectTimeout(700);c.setReadTimeout(700);c.setInstanceFollowRedirects(false);
        try{ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=c.getInputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){out.write(buf,0,n);if(out.size()>65536)throw new IOException("oversized stats");}}
            return new JSONObject(out.toString("UTF-8"));
        }finally{c.disconnect();}
    }
    private String fmt(double x){return RateFormat.perSecond(x); }
    private void poll(int run,int api,int temp) {
        long epoch=attemptId;
        String expected=backend;
        try {
            JSONObject j=summary(api); PayloadStore.Payload p=chosen;if(p==null||!p.miner.equals(j.optString("miner"))||!expected.equals(j.optString("backend")))return;
            JSONArray rates=j.getJSONObject("hashrate").getJSONArray("total"); JSONObject shares=j.getJSONObject("shares");
            double live=rates.optDouble(0,0);
            String d="";
            String status=(j.optBoolean("pool_connected")?"矿池已连接":"矿池未连接 / 重连中")+" · "+j.optString("backend","cpu");
            ui.post(() -> { if(run==generation && running && epoch==attemptId){state.setText(status);poolConnected=j.optBoolean("pool_connected");avgMetric.setText(fmt(rates.optDouble(1,0)));sharesMetric.setText(shares.optLong("accepted")+" / "+shares.optLong("rejected"));if(!nativeRateExpected){rate.setText(fmt(live));recordLive(live);chart.add(live,android.os.SystemClock.elapsedRealtime());}refreshOverview();details.setText(nativeRateExpected?(nativeRateSpan>0?String.format(Locale.US,"RPC采样 %.0f ms · ",nativeRateSpan):"等待有效RPC样本 · ")+(nativeRateGapMs>0?String.format(Locale.US,"UI接收 %.0f ms · ",nativeRateGapMs):"")+d:d);} });
        } catch(Exception e){ ui.post(() -> { if(run==generation && running && epoch==attemptId && !backend.isEmpty()) state.setText("启动 "+backend+" / 等待本地统计 API"); }); }
    }
    private synchronized void halt(String reason) {
        if(bridgeTask!=null&&running)bridgeStopReason=reason;
        synchronized(logLock){if(running){String stopLine="[APP] STOP "+reason;writeLogEvent(logSession,stopLine);addBounded(logTail,stopLine,LOG_LIMIT);addBounded(displayTail,stopLine,DISPLAY_LIMIT);indexLogLocked(stopLine);++logRevision;}}
        if(runExtreme){stopService(new Intent(this,DspService.class));runExtreme=false;extremeToken="";}
        ++generation; ++attemptId; running=false; poolConnected=false; backend=""; nativeRateExpected=false; ui.removeCallbacks(ticker);ui.removeCallbacks(logRefresh);refreshLog(true);
        Process p=process; process=null; if(p!=null)p.destroyForcibly();
        chart.freeze();state.setText(reason);if(Double.isFinite(lastLive)){rate.setText(fmt(lastLive));}else if(!diagnostic){rate.setText("—");} syncFab();pool.setEnabled(true);wallet.setEnabled(true);importPayload.setEnabled(!engineBusy.get());selectPayload.setEnabled(!engineBusy.get());syncFab();extremeSwitch.setEnabled(!engineBusy.get());getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
    // Window-local only: prevent automatic screen timeout while the mining
    // activity is visible. Never wake the display or defeat manual locking.
    // The foreground mining service owns its independent partial wake lock.
    private void updateMiningScreen(){
        if(running&&monitorVisible)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
    @Override protected void onStart(){
        super.onStart();monitorVisible=true;++monitorEpoch;
        ui.removeCallbacks(monitorTick);ui.post(monitorTick);
        if(running&&(runExtreme||labBackground())){ui.removeCallbacks(ticker);ui.post(ticker);ui.removeCallbacks(logRefresh);ui.post(logRefresh);}
        else if(!running)restoreExtreme();
        updateMiningScreen();
    }
    @Override protected void onStop(){
        monitorVisible=false;++monitorEpoch;ui.removeCallbacks(monitorTick);
        if(labBackground()){ui.post(monitorTick);}
        else if(running&&runExtreme){ui.removeCallbacks(ticker);ui.removeCallbacks(logRefresh);}
        else if(running)halt("离开界面，已停止");
        updateMiningScreen();super.onStop();
    }
    @Override protected void onDestroy(){
        if(logPaneMotion!=null){android.animation.ValueAnimator old=logPaneMotion;logPaneMotion=null;old.cancel();}logPaneAnimating=false;
        monitorVisible=false;++monitorEpoch;ui.removeCallbacks(monitorTick);
        if(running&&runExtreme&&bridgeTask==null){running=false;++generation;++attemptId;ui.removeCallbacks(ticker);ui.removeCallbacks(logRefresh);}
        else if(running)halt("应用已关闭");
        disableLab();
        updateMiningScreen();super.onDestroy();
    }
}
