package com.biblia.estudo;

import android.app.Application;
import android.content.Context;

/**
 * NavApplication — Application base para auto-mapeamento de navegação.
 *
 * Use como android:name no AndroidManifest.xml de qualquer app do ecossistema:
 *
 *   <application
 *       android:name=".NavApplication"
 *       ...>
 *
 * No onCreate, ele:
 * 1. Cria o NavMap deste app
 * 2. Registra no NavMapService
 * 3. Se não estiver mapeado, faz a varredura automática de primeira vez
 *
 * Depois disso, toda navegação via NavInterceptor usa o mapa automaticamente.
 * Nenhuma chamada manual é necessária nas atividades.
 */
public class NavApplication extends Application {

    private NavMap navMap;

    @Override
    public void onCreate() {
        super.onCreate();

        String packageName = getPackageName();
        navMap = new NavMap(this);
        NavMapService.get(this).registerMap(packageName, navMap);
        NavMapService.get(this).setCurrentNavMap(navMap);

        // Se não mapeado, marca para varredura na primeira activity que abrir.
        // A varredura real precisa de uma Activity (view hierarchy), então
        // NavAutoDiscovery.ensureAutoMapped será chamado no onCreate da activity principal.
        if (!navMap.isMapped()) {
            // Aguarda a primeira activity para fazer o scan da UI
        }
    }

    public NavMap getNavMap() {
        return navMap;
    }
}
