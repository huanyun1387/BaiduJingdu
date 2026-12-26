package local.jingdu.baidu;
import android.content.pm.PackageInfo;
import dalvik.system.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;
import java.util.*;
import static de.robv.android.xposed.XposedBridge.*;

@SuppressWarnings("deprecation")
public class Probe {
 private static void ok(boolean cond,String key){if(!cond)throw new AssertionError(key);System.out.println("OK "+key);}
 public static void main(String[] argv) throws Throwable {
    if (android.os.Looper.getMainLooper()==null) android.os.Looper.prepareMainLooper();
    if (argv.length != 1 || !argv[0].matches("/data/local/tmp/jingdu-[0-9a-f]{32}"))
        throw new IllegalArgumentException("Expected an isolated emulator test directory");
    ClassLoader host=new PathClassLoader(argv[0]+"/host.apk",ClassLoader.getSystemClassLoader());
    ClassLoader reader=new DelegateLastClassLoader(argv[0]+"/reader.apk",host);
    Entry entry=new Entry();
    LoadPackageParam p=new LoadPackageParam();p.packageName="android";p.processName="android";p.classLoader=host;
    entry.handleLoadPackage(p);
    p.packageName=Entry.APP;p.processName=Entry.APP+":remote";entry.handleLoadPackage(p);
    ok(map.size()==0,"non-target ignored");
    p.processName=Entry.APP;entry.handleLoadPackage(p);ok(map.size()==1,"attach");
    PackageInfo info=new PackageInfo();info.packageName=p.packageName;info.versionCode=1;info.versionName="future";
    entry.start(host,info);ok(map.size()==1,"version guard");
    info.versionCode=514983168;info.versionName="15.89.0.10";
    entry.start(host,info);entry.start(host,info);
    int h=map.size();entry.reader(reader,158900);entry.reader(reader,158900);
    System.out.println("HOST "+h+" READER "+(map.size()-h));
    for(String k:map.keySet())System.out.println("BIND "+k);
    Object[] a={null,true,false,8,1,36,"a","b","c","d",null,null};
    Object[] original=a.clone();
    ok(!simulate("com.baidu.searchbox.bookreader.api.BBAReaderCoreApi.checkEngine",null,a).set,"renderer not skipped");
    original[3]=original[4]=0;ok(Arrays.equals(a,original),"only ad layout args changed");
    String view=Entry.READER+".story.ReaderManagerCallbackImpl.getView";
    ok(!simulate(view,null,"normal",null).set,"normal view retained");
    ok(simulate(view,null,"GET_LITE_READER_PERFORMANCE_AD_VIEW",null).set,"ad view removed");
    ok(simulate("as3.g0.a",null).set,"splash");
    ok(((List)simulate(Entry.APP+".flowvideo.ad.api.AdListBean.getItems",Arrays.asList(1,2)).result).isEmpty(),"video");
    for(String method : new String[]{"getItems","getEshopItems","getHbhItems"}) {
        String listKey=Entry.APP+".flowvideo.ad.api.AdListBean."+method;
        ok(!simulate(listKey,null).set && !simulate(listKey,Collections.emptyList()).set &&
            Collections.emptyList().equals(simulate(listKey,Collections.singletonList("ad")).result),
            "only filter nonempty video ad list "+method);
    }
    ok(Boolean.TRUE.equals(simulate(Entry.APP+".businessadapter.NovelBusiBookShelfAdapter.shelfHideAd",null).result) &&
        Boolean.FALSE.equals(simulate(Entry.APP+".businessadapter.NovelBusiReaderAdapter.canChapterEndAd",null).result),
        "host bookshelf and chapter slots");
    ok(Integer.valueOf(2).equals(simulate("org.geometerplus.android.fbreader.newreader.FBReader.canShowBannerAdPage",null).result),"hide banner");
    String model=Entry.APP+".feed.model.FeedBaseModel";
    Class<?> m=host.loadClass(model);
    Object card=m.getConstructor(host.loadClass(Entry.APP+".feed.model.FeedRuntimeStatus")).newInstance(new Object[]{null});
    Object data=host.loadClass(Entry.APP+".feed.model.FeedItemDataNews").getConstructor().newInstance();
    m.getField("data").set(card,data);
    m.getField("layout").set(card,"news");
    data.getClass().getField("feedFloorType").set(data,"2");
    ok(!simulate(model+".checkValidate",null,card).set,"normal feed retained");
    data.getClass().getField("feedFloorType").set(data,"1");
    ok(simulate(model+".checkValidate",null,card).set,"commercial floor");
    data.getClass().getField("feedFloorType").set(data,null);
    data.getClass().getField("mMode").set(data,"ad");
    ok(simulate(model+".checkValidate",null,card).set,"mode ad");
    m.getField("data").set(card,null);
    m.getField("layout").set(card,"ad_demo");
    ok(simulate(model+".checkValidate",null,card).set,"ad layout");
    String base=Entry.APP+".bookreader.";
    String cfg=base+"storagesp.BBAReaderConfig.";
    ok(!map.containsKey(cfg+"readerHeaderHeight")&&!map.containsKey(cfg+"readerFooterHeight") &&
      !map.containsKey(cfg+"getSpaceValueExp")&&!map.containsKey(base+"jni.BBALayoutEngineInterface.setSpacingTypeValue"),"native page dimensions and spacing");
    Object[] height={"bk",16,108};
    ok(!simulate(base+"api.BBAReaderCoreApi.commerceSetCommentHeight",null,height).set &&
      height[1].equals(16) && height[2].equals(0),"no chapter end strip space");
    Object[] otherHeight={"bk",21,96};
    ok(!simulate(base+"api.BBAReaderCoreApi.commerceSetCommentHeight",null,otherHeight).set &&
       Arrays.equals(otherHeight,new Object[]{"bk",21,96}),"preserve other heights");
    ok(simulate(view,null,"GET_CHAPTER_END_COMMENT_VIEW",null).set &&
      simulate(view,null,"GET_CHAPTER_END_COMMENT_VIEW_FOR_SHIFT",null).set &&
      !simulate(view,null,"GET_READER_RIGHT_TOP_OPERATE_VIEW",null).set,"no chapter end overlay");
    ok(simulate("org.geometerplus.android.fbreader.newreader.FBReader.showJiliLadderView",null).set,"menu promo");
    ok(simulate(view,null,"get_jili_ladder_adview","").set && simulate(view,null,"get_jili_single_adview","").set,"menu prompt");
    ok(!simulate(view,null,"get_lite_reader_ad_view","").set,"required view intact");
    String path=Entry.APP+".novel.ad.jili.view.";
    ok(Reader.isVideoPrompt(reader.loadClass(path+"NovelLadderAdReaderView").getName()) &&
        Reader.isVideoPrompt(reader.loadClass(path+"NovelSingleAdReaderView").getName()) &&
        !Reader.isVideoPrompt("android.widget.TextView"),"only two video prompt types");
    ok(!simulate(Entry.READER+".story.ReaderManagerCallbackImpl.onGetReadFlowCouponView",
        new Object(),null,false).set,"other menu items retained");
    ok(h==10 && map.size()-h==35,"complete signatures");
    map.clear();
    new Entry().reader(reader,158901);
    ok(!map.containsKey(base+"api.BBAReaderCoreApi.checkEngine") &&
        !map.containsKey(base+"api.BBAReaderCoreApi.commerceSetCommentHeight") &&
        !map.containsKey(base+"reader.BBAReaderHeader.c") &&
        !map.containsKey(base+"reader.BBAReaderFooter.c") &&
        !map.containsKey("b0.a.m") && !map.containsKey("w1.e.e") &&
        !simulate(view,null,"GET_CHAPTER_END_COMMENT_VIEW",null).set,
        "skip layout and short names for other plugin versions");
    System.out.println("PASS");
 }
}
