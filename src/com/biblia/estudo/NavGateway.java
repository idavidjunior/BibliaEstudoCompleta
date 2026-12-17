package com.biblia.estudo;

import android.content.Context;
import android.content.Intent;
import android.app.Activity;

/**
 * NavGateway — porta única de entrada para toda navegação do ecossistema.
 *
 * Toda vez que houver um pedido de acesso, navegação, clique ou abertura de
 * tela em qualquer app do ecossistema, a chamada deve passar por aqui:
 *
 *   NavGateway.get(ctx).go("abrir_configuracoes");
 *
 * O gateway consulta o NavMap do app de destino e navega direto ao alvo,
 * sem varrer a tela nem tentar seletores alternativos. Se o app ainda não
 * foi mapeado, ele faz a varredura de primeira vez automaticamente.
 */
public class NavGateway {

    private static volatile NavGateway instance;
    private final Context ctx;

    private NavGateway(Context ctx) {
        this.ctx = ctx.getApplicationContext();
    }

    public static NavGateway get(Context ctx) {
        if (instance == null) {
            synchronized (NavGateway.class) {
                if (instance == null) {
                    instance = new NavGateway(ctx);
                }
            }
        }
        return instance;
    }

    /**
     * Navegação direta por ação. É o método que todo o ecossistema deve
     * chamar quando quiser acessar algo em um app.
     *
     * @param action nome da ação (ex: "abrir_configuracoes", "ir_para_historico",
     *               "iniciar_monitoramento")
     * @return true se navegou com sucesso usando o mapa
     */
    public boolean go(String action) {
        NavMap navMap = NavMapService.get(ctx).currentNavMap();
        if (navMap == null) return false;

        // Garante que o app esteja mapeado (varredura de primeira vez se necessário)
        Activity top = topActivity();
        if (top != null && !navMap.isMapped()) {
            NavMapScanner.scan(top, navMap);
        }

        return navMap.navigate(action);
    }

    /**
     * Navegação direta para um app específico do ecossistema.
     * Útil quando o gerenciador central quer navegar em outro app.
     *
     * @param packageName pacote do app alvo (ex: "com.umgrau.detecradar")
     * @param action      nome da ação
     * @return true se navegou com sucesso
     */
    public boolean go(String packageName, String action) {
        // Resolve o NavMap do pacote alvo via NavMapService
        NavMap navMap = NavMapService.get(ctx).navMapForPackage(packageName);
        if (navMap == null) return false;
        return navMap.navigate(action);
    }

    /** Registra um acerto no mapa (aumenta confiança do caminho usado). */
    public void hit(String action) {
        NavMap navMap = NavMapService.get(ctx).currentNavMap();
        if (navMap != null) navMap.hit(action);
    }

    /**
     * Força remapeamento completo de uma activity (útil após mudanças de layout).
     */
    public void remap(Activity activity) {
        NavMap navMap = NavMapService.get(ctx).currentNavMap();
        if (activity != null && navMap != null) {
            NavMapService.get(ctx).remap(activity, navMap);
        }
    }

    /** Retorna o mapa de navegação corrente do app. */
    public NavMap currentMap() {
        return NavMapService.get(ctx).currentNavMap();
    }

    // ---------- helpers internos ----------

    private Activity topActivity() {
        // Tenta recuperar a activity no topo da pilha via contexto
        if (ctx instanceof Activity) return (Activity) ctx;
        return null;
    }
}
