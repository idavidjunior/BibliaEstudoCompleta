package com.biblia.estudo;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.Map;

/**
 * Mapa de navegação genérico.
 *
 * Primeira vez que um app/programa é aberto: varre e indexa todos os elementos
 * navegáveis (botões, telas, campos, menus) com identificador estável (id da
 * view, texto, activity de destino). Nas vezes seguintes, a navegação vai
 * direto ao alvo consultando o mapa — sem varrer a tela nem tentar
 * seletores alternativos.
 *
 * O mapa é persistido por app em SharedPreferences e é inválido apenas o
 * elemento que mudar (reaprendizado seletivo). Qualquer app do ecossistema
 * pode embarcar esta classe e usá-la do mesmo jeito.
 */
public class NavMap {

    private static final String PREFS = "nav_map_prefs";
    private static final String KEY_MAPPED = "nav_mapped";
    private static final int MAX_ENTRIES = 2000;

    private final Context ctx;
    private final SharedPreferences prefs;
    private final Map<String, NavEntry> entries = new HashMap<>();
    private boolean mapped = false;

    public NavMap(Context ctx) {
        this.ctx = ctx.getApplicationContext();
        this.prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.mapped = prefs.getBoolean(KEY_MAPPED, false);
        loadEntries();
    }

    /** Retorna true se este app já foi mapeado (primeira vez já feita). */
    public boolean isMapped() {
        return mapped;
    }

    /**
     * Marca o app como mapeado. Chave para pular a varredura completa nas
     * vezes seguintes.
     */
    public void setMapped(boolean mapped) {
        this.mapped = mapped;
        prefs.edit().putBoolean(KEY_MAPPED, mapped).apply();
    }

    /**
     * Registra um elemento navegável no mapa.
     *
     * @param action          nome da ação (ex: "abrir_configuracoes", "ir_para_historico")
     * @param viewId          id do view no layout (ex: "btnConfig")
     * @param viewType        tipo do view (ex: "android.widget.Button")
     * @param label           rótulo legível (ex: "Abrir configurações")
     * @param targetClass     classe de destino (ex: SettingsActivity.class) ou null se ação local
     * @param sourceActivity  activity onde o elemento está
     */
    public void register(String action, String viewId, String viewType,
                         String label, Class<?> targetClass, String sourceActivity) {
        if (entries.size() >= MAX_ENTRIES) return;

        NavEntry e = new NavEntry();
        e.action = action;
        e.viewId = viewId;
        e.viewType = viewType;
        e.label = label;
        e.targetClass = targetClass != null ? targetClass.getName() : null;
        e.sourceActivity = sourceActivity;
        e.hits = 0;
        entries.put(action, e);
        saveEntry(e);
    }

    /**
     * Navegação direta. Dada uma ação, consulta o mapa e abre o destino sem
     * varrer a tela.
     *
     * @param action nome da ação desejada
     * @return true se encontrou e executou a navegação, false se não mapeado
     */
    public boolean navigate(String action) {
        NavEntry e = entries.get(action);
        if (e == null) return false;

        if (e.targetClass != null && !e.targetClass.isEmpty()) {
            try {
                Class<?> cls = Class.forName(e.targetClass);
                ctx.startActivity(new Intent(ctx, cls));
                hit(action);
                return true;
            } catch (Exception ex) {
                return false;
            }
        }

        hit(action);
        return true; // ação local na mesma tela
    }

    /** Registra um acerto no mapa (aumenta confiança daquele caminho). */
    public void hit(String action) {
        NavEntry e = entries.get(action);
        if (e != null) {
            e.hits++;
            saveEntry(e);
        }
    }

    /** Atualiza (reaprende) apenas uma entrada quando o elemento muda. */
    public void update(String action, String viewId, String viewType, String label,
                       Class<?> targetClass, String sourceActivity) {
        NavEntry e = entries.get(action);
        if (e == null) {
            e = new NavEntry();
            e.action = action;
        }
        e.viewId = viewId;
        e.viewType = viewType;
        e.label = label;
        e.targetClass = targetClass != null ? targetClass.getName() : null;
        e.sourceActivity = sourceActivity;
        e.hits = 0;
        entries.put(action, e);
        saveEntry(e);
    }

    /** Remove uma entrada do mapa. */
    public void remove(String action) {
        entries.remove(action);
        prefs.edit().remove("nav_e_" + action.hashCode()).apply();
        rebuildPersistence();
    }

    public NavEntry get(String action) {
        return entries.get(action);
    }

    public Map<String, NavEntry> all() {
        return entries;
    }

    /** Quantidade de entradas mapeadas. */
    public int size() {
        return entries.size();
    }

    // ---------- persistência ----------

    private void loadEntries() {
        int count = prefs.getInt("nav_count", 0);
        for (int i = 0; i < count; i++) {
            String p = "nav_e_" + i + "_";
            String action = prefs.getString(p + "action", null);
            if (action == null) continue;
            NavEntry e = new NavEntry();
            e.action = action;
            e.screen = prefs.getString(p + "screen", "");
            e.viewId = prefs.getString(p + "viewId", "");
            e.viewType = prefs.getString(p + "viewType", "");
            e.label = prefs.getString(p + "label", "");
            e.targetClass = prefs.getString(p + "targetClass", null);
            e.sourceActivity = prefs.getString(p + "sourceActivity", "");
            e.hits = prefs.getInt(p + "hits", 0);
            entries.put(action, e);
        }
    }

    private void saveEntry(NavEntry e) {
        // Reescreve todas (simples e confiável para este tamanho)
        rebuildPersistence();
    }

    private void rebuildPersistence() {
        SharedPreferences.Editor ed = prefs.edit();
        ed.putInt("nav_count", entries.size());
        int i = 0;
        for (Map.Entry<String, NavEntry> me : entries.entrySet()) {
            String p = "nav_e_" + i + "_";
            NavEntry en = me.getValue();
            ed.putString(p + "action", en.action);
            ed.putString(p + "screen", en.screen);
            ed.putString(p + "viewId", en.viewId);
            ed.putString(p + "viewType", en.viewType);
            ed.putString(p + "label", en.label);
            ed.putString(p + "targetClass", en.targetClass);
            ed.putString(p + "sourceActivity", en.sourceActivity);
            ed.putInt(p + "hits", en.hits);
            i++;
        }
        ed.apply();
    }

    /** Entrada do mapa de navegação. */
    public static class NavEntry {
        public String screen;
        public String action;
        public String viewId;
        public String viewType;
        public String label;
        public String targetClass; // pode ser null (ação local na mesma tela)
        public String sourceActivity;
        public int hits;
    }
}
