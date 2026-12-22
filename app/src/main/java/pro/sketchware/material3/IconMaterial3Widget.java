package pro.sketchware.material3;

import android.content.Context;

import com.besome.sketch.beans.ViewBean;
import com.besome.sketch.editor.view.AndroidxOrMaterialView;
import com.besome.sketch.editor.view.palette.IconBase;

/**
 * Palette entry for every Material 3 / Forge special widget. One class for
 * all specs in {@link Material3Widgets}; implements AndroidxOrMaterialView so
 * the editor requires the AppCompat/Material library like MaterialButton does.
 */
public class IconMaterial3Widget extends IconBase implements AndroidxOrMaterialView {

    private final Material3Widgets.Spec spec;

    public IconMaterial3Widget(Context context, Material3Widgets.Spec spec) {
        super(context);
        this.spec = spec;
        setWidgetImage(spec.iconRes);
        setWidgetName(spec.title);
        setName(spec.title);
    }

    @Override
    public ViewBean getBean() {
        return spec.createBean();
    }
}
