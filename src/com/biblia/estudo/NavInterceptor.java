package com.biblia.estudo;

import android.content.Context;
import android.content.Intent;
import android.app.Activity;

/**
 * NavInterceptor — intercepta TODA navegação do ecossistema automaticamente.
 *
 * Em vez de chamar startActivity diretamente, todo código do app deve passar por aqui:
 *
 *   NavInterceptor.startActivity(ctx, "abrir_configuracoes");
 *
 * O interceptor consulta o NavMap do app e navega direto ao alvo, sem varrer a tela.
 * Se o app ainda não foi mapeado, ele faz o mapeamento de primeira vez automaticamente.
 *
 * Isso elimina a necessidade de chamar NavMap.navigate() manualmente em cada botão.
 * Basta usar NavInterceptor.startActivity() em qualquer lugar onde antes se usava
 * startActivity(new Intent(...)), e o mapa é usado automaticamente.
 */
public class NavInterceptor {

    private NavInterceptor() {}

    /**
     * Navegação interceptada automaticamente pelo mapa.
     *
     * @param ctx     contexto
     * @param action  nome da ação (ex: "abrir_configuracoes", "ir_para_historico")
     * @return true se navegou usando o mapa, false se não encontrou a ação
     */
    public static boolean startActivity(Context ctx, String action) {
        if (ctx == null || action == null) return false;

        NavMap navMap = NavMapService.get(ctx).currentNavMap();
        if (navMap == null) return false;

        // Garante mapeamento de primeira vez se necessário
        if (!navMap.isMapped() && ctx instanceof Activity) {
            NavAutoDiscovery.ensureAutoMapped((Activity) ctx, navMap, ctx.getPackageName());
        }

        return navMap.navigate(action);
    }

    /**
     * Navegação para um app específico do ecossistema pelo pacote.
     *
     * @param ctx         contexto
     * @param packageName pacote do app alvo
     * @param action      nome da ação
     * @return true se navegou com sucesso
     */
    public static boolean startActivity(Context ctx, String packageName, String action) {
        if (ctx == null || packageName == null || action == null) return false;

        NavMap navMap = NavMapService.get(ctx).navMapForPackage(packageName);
        if (navMap == null) return false;

        if (!navMap.isMapped()) {
            // Mapa ainda não existe para este app; não podemos navegar direto
            return false;
        }

        return navMap.navigate(action);
    }

    /**
     * Abre uma activity direta por classe (fallback quando não há ação mapeada).
     * Usa o mapa se houver, senão abre direto.
     */
    public static boolean startActivity(Class<?> cls, Context ctx) {
        if (ctx == null || cls == null) return false;
        try {
            ctx.startActivity(new Intent(ctx, cls));
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
