package local.jingdu.baidu;

import android.view.View;
import android.view.ViewGroup;

/** Leave the dimensions and typography of both pre-rendered pages and live pages identical. */
final class Immersive {
    private static final String BOOK = Entry.APP + ".bookreader.";

    static void install(Hooks h) {
        // Native checkEngine normally reserves a 108-unit area for the inline three-button strip.
        // Suppress just that slot, together with its matching view in Reader. No other content changes.
        h.bind(BOOK+"api.BBAReaderCoreApi", "commerceSetCommentHeight", true, void.class,
                false, p -> {
                    if (Integer.valueOf(108).equals(p.args[2])) {
                        p.args[2]=0;
                        h.entry.once("小说 · 取消章末悬浮条占位");
                    }
                }, String.class, int.class, int.class);
        style(h, "Header");
        style(h, "Footer");
    }

    private static void style(Hooks h, String kind) {
        // Called once at view creation, before either rendering path is measured.
        // Alpha on the children avoids touching the reader's own transition animation on the parent.
        h.bind(BOOK+"reader.BBAReader"+kind, "c", false, void.class, true, p -> {
            View inner = ((ViewGroup)p.thisObject).getChildAt(0);
            if (!(inner instanceof ViewGroup)) return;
            ViewGroup row=(ViewGroup)inner;
            for (int i=0; i<row.getChildCount(); i++) {
                View child=row.getChildAt(i);
                switch (child.getId()) {
                    case 0x60080b13: child.setAlpha(0.72f); break; // chapter
                    case 0x600800b2: child.setAlpha(0.52f); break; // battery
                    case 0x600800d4: child.setAlpha(0.61f); break; // clock
                    case 0x600800d3: child.setAlpha(0.75f); break; // progress
                }
            }
        });
    }
}
