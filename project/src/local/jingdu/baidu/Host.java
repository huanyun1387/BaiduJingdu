package local.jingdu.baidu;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;

final class Host {
    static void install(Hooks h) {
        try {
            // All callers branch on null, including cold start and resume.
            h.fixed("as3.g0", "a", true, h.cls("as3.e0"), null, "开屏 · 选择无广告分支");
        } catch (Throwable t) { h.warn("开屏", t); }
        feed(h);
        String adList = Entry.APP + ".flowvideo.ad.api.AdListBean";
        for (String key : new String[]{"getItems","getEshopItems","getHbhItems"}) {
            h.bind(adList, key, false, List.class, true, p -> {
                List<?> items = (List<?>) p.getResult();
                if (items != null && !items.isEmpty()) {
                    p.setResult(Collections.emptyList());
                    h.entry.once("短视频 · 过滤独立广告列表");
                }
            });
        }
        h.fixed(Entry.APP+".businessadapter.NovelBusiBookShelfAdapter", "shelfHideAd",
                true, boolean.class, true, "小说 · 书架隐藏广告");
        h.fixed(Entry.APP+".businessadapter.NovelBusiReaderAdapter", "canChapterEndAd",
                true, boolean.class, false, "小说 · 关闭章末广告位");
    }

    private static void feed(Hooks h) {
        try {
            String owner = Entry.APP+".feed.model.FeedBaseModel";
            Class<?> model = h.cls(owner), result = h.cls("pq2.y");
            Field layout = model.getField("layout"), data = model.getField("data");
            Field mode = data.getType().getField("mMode");
            Field floor = data.getType().getField("feedFloorType");
            Field noAd = result.getField("c"), code = result.getField("a");
            Field description = result.getField("b");
            if (noAd.getType() != result || layout.getType() != String.class) return;
            // The host rejects an individual card before it computes list and adapter positions.
            h.bind(owner, "checkValidate", true, result, false, p -> {
                Object item = p.args[0];
                if (item == null) return;
                Object payload = data.get(item);
                String style = (String) layout.get(item);
                if ((style == null || !style.startsWith("ad_")) &&
                    (payload == null || (!"ad".equals(mode.get(payload)) &&
                     !"1".equals(floor.get(payload))))) return;
                Object reject = noAd.get(null);
                if (reject != null && code.getInt(reject) == -2 && "NO AD".equals(description.get(reject))) {
                    p.setResult(reject);
                    h.entry.once("信息流 · 已过滤广告卡片");
                }
            }, model);
        } catch (Throwable t) { h.warn("信息流", t); }
    }
}
