package com.biblia.estudo;

import android.app.Activity;
import android.content.Context;

import java.util.HashMap;
import java.util.Map;

/**
 * Serviço único de navegação do ecossistema.
 *
 * Gerencia um NavMap por app (identificado pelo pacote/activity). É o ponto
 * de entrada para qualquer tela do app:
 *
 *   1. no onCreate:  NavMapService.get(this).ensureMapped(activity, navMap)
 *   2. para navegar:  NavGateway.get(this).go("abrir_configuracoes")
 *
 * Garante que a varredura de primeira vez rode apenas uma vez por app e que
 * todas as navegações seguintes usem o mapa direto.
 */
public class NavMapService {

    private static volatile NavMapService instance;
    private final Context ctx;
    private final Map<String, NavMap> mapsByPackage = new HashMap<>();
    private NavMap currentNavMap;

    private NavMapService(Context ctx) {
        this.ctx = ctx.getApplicationContext();
    }

    public static NavMapService get(Context ctx) {
        if (instance == null) {
            synchronized (NavMapService.class) {
                if (instance == null) {
                    instance = new NavMapService(ctx);
                }
            }
        }
        return instance;
    }

    /**
     * Registra um NavMap para um pacote de app. Permite navegar entre apps
     * do ecossistema pelo nome do pacote.
     */
    public void registerMap(String packageName, NavMap navMap) {
        if (packageName == null || navMap == null) return;
        mapsByPackage.put(packageName, navMap);
        currentNavMap = navMap;
    }

    /** Retorna o NavMap de um pacote específico, ou null se não registrado. */
    public NavMap navMapForPackage(String packageName) {
        if (packageName == null) return null;
        return mapsByPackage.get(packageName);
    }

    /** Retorna o NavMap corrente do app em execução. */
    public NavMap currentNavMap() {
        return currentNavMap;
    }

    /** Define o NavMap corrente (chamado quando uma activity entra em foco). */
    public void setCurrentNavMap(NavMap navMap) {
        this.currentNavMap = navMap;
    }

    /**
     * Garante que o app esteja mapeado. Na primeira chamada, faz a varredura
     * completa da activity. Nas seguintes, usa o mapa já persistido.
     *
     * @param activity activity atual
     * @param navMap   instância do NavMap deste app
     */
    public void ensureMapped(Activity activity, NavMap navMap) {
        if (activity == null || navMap == null) return;
        if (!navMap.isMapped()) {
            NavMapScanner.scan(activity, navMap);
        }
    }

    /**
     * Navegação direta em um mapa específico.
     *
     * @param navMap mapa de navegação do app
     * @param action nome da ação
     * @return true se navegou com sucesso
     */
    public boolean go(NavMap navMap, String action) {
        if (navMap == null) return false;
        return navMap.navigate(action);
    }

    /** Registra acerto em um mapa (aumenta confiança do caminho). */
    public void hit(NavMap navMap, String action) {
        if (navMap != null) navMap.hit(action);
    }

    /** Reaprende uma entrada específica quando o elemento muda. */
    public void relearn(NavMap navMap, String action, String viewId, String viewType,
                        String label, Class<?> targetClass, String sourceActivity) {
        if (navMap != null) {
            navMap.update(action, viewId, viewType, label, targetClass, sourceActivity);
        }
    }

    /** Força novo mapeamento completo de uma activity (útil após mudanças de layout). */
    public void remap(Activity activity, NavMap navMap) {
        if (activity == null || navMap == null) return;
        navMap.setMapped(false);
        NavMapScanner.scan(activity, navMap);
    }
}
