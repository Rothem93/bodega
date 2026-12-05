package com.molinero.bodega;

import android.os.Build;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

/**
 * Pide el permiso de red local (ACCESS_LOCAL_NETWORK), que Android 17 exige para llegar a un backend en la wifi de
 * la bodega o al Mac desde el emulador. Lo llama el frontend al arrancar solo si la URL de la API es local
 * (src/app/shared/red-local.ts). En versiones anteriores de Android el permiso no existe y se da por concedido.
 */
@CapacitorPlugin(
        name = "RedLocal",
        permissions = @Permission(alias = RedLocalPlugin.ALIAS, strings = { "android.permission.ACCESS_LOCAL_NETWORK" })
)
public class RedLocalPlugin extends Plugin {

    static final String ALIAS = "redLocal";
    /** Android 17. */
    private static final int API_RED_LOCAL = 37;

    @PluginMethod
    public void solicitar(PluginCall call) {
        if (Build.VERSION.SDK_INT < API_RED_LOCAL || getPermissionState(ALIAS) == PermissionState.GRANTED) {
            responder(call, true);
            return;
        }
        requestPermissionForAlias(ALIAS, call, "resultado");
    }

    @PermissionCallback
    private void resultado(PluginCall call) {
        responder(call, getPermissionState(ALIAS) == PermissionState.GRANTED);
    }

    private static void responder(PluginCall call, boolean concedido) {
        var respuesta = new JSObject();
        respuesta.put("concedido", concedido);
        call.resolve(respuesta);
    }
}
