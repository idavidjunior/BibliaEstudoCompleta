package com.biblia.estudo;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Spinner;
import android.widget.ListView;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

/**
 * Varredura automática da hierarquia de views de uma Activity.
 *
 * Percorre toda a árvore de views (ViewGroup > View) e registra no NavMap
 * cada elemento navegável que encontrar: Button, ImageButton, CheckBox,
 * Spinner, ListView, EditText e TextView com id definido. Usa o id do view
 * como identificador estável e a activity atual como sourceActivity.
 *
 * Qualquer app do ecossistema pode chamar NavMapScanner.scan(activity, navMap)
 * no onCreate para mapear a tela automaticamente na primeira vez.
 */
public class NavMapScanner {

    private NavMapScanner() {}

    /**
     * Varredura completa de uma Activity. Registra no NavMap todos os
     * elementos navegáveis encontrados na view hierarchy.
     *
     * @param activity activity a ser escaneada
     * @param navMap   mapa de navegação onde registrar os elementos
     */
    public static void scan(Activity activity, NavMap navMap) {
        if (activity == null || navMap == null) return;

        View root = activity.getWindow().getDecorView().findViewById(android.R.id.content);
        if (root == null) return;

        String source = activity.getClass().getSimpleName();
        String screen = screenName(source);
        int index = 0;

        index = scanView(root, screen, source, index, navMap);

        // Marca apenas se encontrou algo (evita mapeamento vazio)
        if (navMap.size() > 0) {
            navMap.setMapped(true);
        }
    }

    private static int scanView(View view, String screen, String source,
                                int index, NavMap navMap) {
        if (view == null) return index;

        String viewId = resolveViewId(view);
        String label = resolveLabel(view);
        String type = view.getClass().getName();

        // Elementos navegáveis: clicáveis, editáveis, ou com id definido
        boolean navigable = isClickable(view) || isEditable(view) || viewId != null;

        if (navigable && viewId != null && label != null && !label.isEmpty()) {
            String action = makeAction(screen, viewId, index);
            Class<?> target = resolveTargetClass(view, activityClass(source));
            navMap.register(action, viewId, type, label, target, source);
            index++;
        }

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            int count = group.getChildCount();
            for (int i = 0; i < count; i++) {
                index = scanView(group.getChildAt(i), screen, source, index, navMap);
            }
        }

        return index;
    }

    private static String resolveViewId(View view) {
        if (view == null) return null;
        int id = view.getId();
        if (id == View.NO_ID) return null;
        return view.getContext().getResources().getResourceEntryName(id);
    }

    private static String resolveLabel(View view) {
        if (view == null) return null;
        if (view instanceof Button) {
            CharSequence t = ((Button) view).getText();
            return t != null ? t.toString() : null;
        }
        if (view instanceof TextView) {
            CharSequence t = ((TextView) view).getText();
            return t != null ? t.toString() : null;
        }
        if (view instanceof CheckBox) {
            CharSequence t = ((CheckBox) view).getText();
            return t != null ? t.toString() : null;
        }
        if (view instanceof ImageButton) {
            // ImageButton geralmente não tem texto; usa contentDescription
            CharSequence d = view.getContentDescription();
            return d != null ? d.toString() : null;
        }
        if (view instanceof Spinner) {
            return "spinner";
        }
        if (view instanceof EditText) {
            return "campo_texto";
        }
        if (view instanceof ListView) {
            return "lista";
        }
        return null;
    }

    private static boolean isClickable(View view) {
        return view.isClickable();
    }

    private static boolean isEditable(View view) {
        return view instanceof EditText;
    }

    private static String screenName(String source) {
        if (source == null) return "tela";
        if (source.endsWith("Activity")) {
            return source.substring(0, source.length() - "Activity".length()).toLowerCase();
        }
        return source.toLowerCase();
    }

    private static String makeAction(String screen, String viewId, int index) {
        return screen + "_" + viewId + "_" + index;
    }

    private static Class<?> activityClass(String source) {
        try {
            return Class.forName("com.umgrau.detecradar." + source);
        } catch (Exception e) {
            return null;
        }
    }

    private static Class<?> resolveTargetClass(View view, Class<?> sourceActivity) {
        // Por padrão não resolve target automático (requereria análise de Intent).
        // O desenvolvedor pode sobrescrever ou usar NavMap.register manualmente.
        return null;
    }
}
