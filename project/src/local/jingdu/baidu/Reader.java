package local.jingdu.baidu;

import android.content.Context;
import android.graphics.Point;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

final class Reader {
    private static final String CORE = Entry.APP+".bookreader.api.BBAReaderCoreApi";
    private static final String CALLBACK = Entry.READER+".story.ReaderManagerCallbackImpl";
    private static final String FULL = "org.geometerplus.android.fbreader.newreader.FBReader";
    private static final String LITE = Entry.APP+".reader.litereader.view.newreader.LiteReaderActivity";
    private static final String BANNER = "小说 · 横幅隐藏";
    private static final String FLOAT = "小说 · 悬浮广告隐藏";
    private static final String INSERT = "小说 · 跳过动态插页";

    static void install(Hooks h, boolean bundled) {
        // Only edit the frequency and layout style. Never skip a chapter callback or renderer.
        if (bundled) {
            h.bind(CORE, "checkEngine", true, void.class, false, p -> {
                boolean hadAd = !Integer.valueOf(0).equals(p.args[3]);
                p.args[3] = 0;
                p.args[4] = 0;
                h.entry.once("小说 · 正文排版已执行");
                if (hadAd) h.entry.once("小说 · 已清除非零广告频率");
            }, Rect.class, boolean.class, boolean.class, int.class, int.class, int.class,
                    String.class, String.class, String.class, String.class, Point.class, Point.class);
        }
        h.fixed(CORE, "commerceDynamicLayoutScreenAd", true, void.class, null, INSERT,
                String.class, int.class, int.class);
        h.fixed(CALLBACK, "getLightReaderAdCanShow", false, boolean.class, false, BANNER);
        h.fixed(CALLBACK, "getRecentAdTextLinkType", false, int.class, 0, "小说 · 过滤文链广告");
        h.fixed(CALLBACK, "showDownloadAdAwakeMenuView", false, boolean.class, false, FLOAT,
                boolean.class, String.class);
        h.fixed(CALLBACK, "verticalAdStartForce", false, boolean.class, false, INSERT,
                String.class, boolean.class, String.class);
        h.fixed(Entry.APP+".novel.ad.inner.controller.ReaderAdViewProcessor", "canShowForceAd",
                false, boolean.class, false, INSERT);
        // The full menu also has a separate slot for coupons, listening, or a reward-video promo.
        // Retain all the ordinary actions. yd.i.c does not insert a slot for a null result.
        h.bind(CALLBACK, "onGetReadFlowCouponView", false, View.class, true, p -> {
            Object result=p.getResult();
            if (result == null) return;
            if (isVideoPrompt(result.getClass().getName())) {
                p.setResult(null);
                h.entry.once("小说 · 已移除刷视频浮窗");
            }
        }, Context.class, boolean.class);
        h.bind(CALLBACK, "getView", false, View.class, false, p -> {
            if (bundled && ("GET_CHAPTER_END_COMMENT_VIEW".equals(p.args[0]) ||
                    "GET_CHAPTER_END_COMMENT_VIEW_FOR_SHIFT".equals(p.args[0]))) {
                p.setResult(null);
                h.entry.once("小说 · 隐藏章末悬浮条");
                return;
            }
            if ("get_jili_single_adview".equals(p.args[0]) || "get_jili_ladder_adview".equals(p.args[0])) {
                p.setResult(null);
                h.entry.once("小说 · 隐藏菜单视频推广");
                return;
            }
            if ("GET_LITE_READER_NONSTANDRAD_AD_VIEW".equals(p.args[0]) ||
                "GET_LITE_READER_PERFORMANCE_AD_VIEW".equals(p.args[0])) {
                p.setResult(null);
                h.entry.once(FLOAT);
            }
        }, String.class, Object.class);
        h.fixed(Entry.APP+".bookreader.storagesp.BBAReaderConfig", "bottomBannerAdHeight",
                false, int.class, 0, "小说 · 收回底部占位");
        for (String c : new String[]{FULL, LITE}) {
            h.fixed(c, "isCurrentBannerShow", false, boolean.class, false, BANNER);
            h.skip(c, "showBottomBannerAdDefault", BANNER);
            h.skip(c, "showJiliLadderView", "小说 · 隐藏菜单视频推广");
        }
        if (bundled) {
            // In this build 2 means GONE. Zero would leave the preceding state unchanged.
            h.fixed(FULL, "canShowBannerAdPage", false, int.class, 2, BANNER);
            h.fixed(FULL, "canShowBannerAdPageOld", false, int.class, 2, BANNER);
        }
        h.skip(FULL, "showDefaultBottomBannerAd", BANNER);
        h.skip(FULL, "showReaderPerformanceAdView", FLOAT);
        h.skip(LITE, "showPerformanceAdView", FLOAT);
        h.skip(LITE, "showBannerAd", BANNER);
        h.skip(LITE, "showBottomBannerAd", BANNER, View.class, String.class);
        h.skip(Entry.APP+".reader.litereader.view.viewholder.OperateBannerViewHolder",
                "showAdBannerView", BANNER);
        h.skip(Entry.READER+".novel.shelf.adapter.base.a", "insertAd", "小说 · 跳过书架插入", boolean.class);
        if (bundled) {
            specific(h);
            Immersive.install(h);
        }
    }

    static boolean isVideoPrompt(String name) {
        String path = Entry.APP + ".novel.ad.jili.view.";
        return (path+"NovelLadderAdReaderView").equals(name) || (path+"NovelSingleAdReaderView").equals(name);
    }

    private static void specific(Hooks h) {
        for (String c : new String[]{"LightReaderBannerViewProcessor","ReaderBannerViewProcessor"})
            h.skip(Entry.APP+".novel.ad.banner.manager."+c, "c", "小说 · 停止横幅请求", boolean.class);
        for (String name : new String[]{"a","b"})
            h.fixed(Entry.READER+".story.readflow.f", name, false, boolean.class, false, FLOAT);
        h.fixed(Entry.APP+".reader.view.g", "E1", true, boolean.class, false,
                INSERT, int.class, long.class, boolean.class);
        try {
            if (matches(h, "b0.a", "e", Entry.APP+".bookreader.reader.BBAReaderContainer"))
                h.skip("b0.a", "m", "小说 · 停止内页广告请求", int.class, int.class, int.class);
        } catch (Throwable t) { h.warn("内页", t); }
        try {
            if (matches(h, "w1.e", "c", Entry.APP+".novel.newplayer.view.NormalAdView") &&
                h.cls("w1.e").getDeclaredMethod("p", int.class, ViewGroup.class, int.class).getReturnType() == void.class)
                h.fixed("w1.e", "e", false, boolean.class, false, "听书 · 隐藏普通广告卡", int.class);
        } catch (Throwable t) { h.warn("听书", t); }
    }

    private static boolean matches(Hooks h, String name, String accessor, String anchor) throws Exception {
        Class<?> c = h.cls(name);
        Method m = c.getDeclaredMethod(accessor);
        return c.getClassLoader() == h.loader && h.cls(anchor).getClassLoader() == h.loader &&
                Modifier.isStatic(m.getModifiers()) && m.getReturnType() == c;
    }
}
