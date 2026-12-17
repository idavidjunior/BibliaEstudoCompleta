package com.biblia.estudo;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.util.List;

/**
 * NavAutoDiscovery — detecção automática de apps e disparo de mapeamento de primeira vez.
 *
 * O ecossistema não deve exigir pedido manual. Esta classe é chamada no boot
 * de cada app e:
 * 1. Detecta se o app atual já foi mapeado (NavMap.isMapped())
 * 2. Se não, faz a varredura automática da UI (NavMapScanner.scan)
 * 3. Detecta outros apps instalados no dispositivo que ainda não tenham mapa
 * 4. Registra aqueles apps no NavMapService para navegação entre apps
 *
 * Toda navegação passa então pelo NavGateway, que consulta o mapa direto.
 */
public class NavAutoDiscovery {

    private NavAutoDiscovery() {}

    /**
     * Chame no onCreate da activity principal de cada app.
     * Faz o mapeamento automático de primeira vez se ainda não houver mapa.
     *
     * @param activity activity atual
     * @param navMap   NavMap deste app
     * @param packageName pacote do app atual
     */
    public static void ensureAutoMapped(Activity activity, NavMap navMap, String packageName) {
        if (activity == null || navMap == null || packageName == null) return;

        // 1. Se já mapeado, pula a varredura
        if (navMap.isMapped()) {
            // Ainda assim garante que esteja registrado no service para navegação entre apps
            NavMapService.get(activity).registerMap(packageName, navMap);
            NavMapService.get(activity).setCurrentNavMap(navMap);
            return;
        }

        // 2. Primeira vez: varredura automática da UI desta activity
        NavMapScanner.scan(activity, navMap);
        navMap.setMapped(true);

        // 3. Registra no serviço para navegação entre apps do ecossistema
        NavMapService.get(activity).registerMap(packageName, navMap);
        NavMapService.get(activity).setCurrentNavMap(navMap);

        // 4. Descobre outros apps instalados sem mapa (para navegação entre apps)
        discoverOtherApps(activity, packageName);
    }

    private static void discoverOtherApps(Context ctx, String currentPackage) {
        PackageManager pm = ctx.getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(mainIntent, 0);

        if (apps == null) return;

        for (ResolveInfo info : apps) {
            String pkg = info.activityInfo.packageName;
            if (pkg.equals(currentPackage)) continue;
            if (pkg.startsWith("android.")) continue;
            if (pkg.startsWith("com.android.")) continue;
            if (pkg.startsWith("com.google.")) continue;
            if (pkg.startsWith("com.samsung.")) continue;

            // Só registra o pacote; o mapa real será criado quando o usuário
            # abrir esse app pela primeira vez (seu NavMap fará ensureAutoMapped lá)
            NavMapService.get(ctx).registerMap(pkg, null);
        }
    }
}
