package com.minepets;
import net.minecraft.network.chat.Component;
/** Client-language components for common messages; dynamic legacy text remains readable. */
public final class Messages {
    private Messages() {}
    public static Component text(String text){
        String key=switch(text){
            case "Seguir de cerca" -> "message.minepets.mode.close";
            case "Seguir" -> "message.minepets.mode.follow";
            case "Esperar" -> "message.minepets.mode.wait";
            case "Deambular" -> "message.minepets.mode.wander";
            case "Modo cueva" -> "message.minepets.mode.cave";
            case "Seleccionado: pulsa sobre un bloque para fijar su hogar" -> "message.minepets.home.select";
            case "Hogar asignado" -> "message.minepets.home.set";
            case "Primero asigna un hogar" -> "message.minepets.home.required";
            case "Repite Shift + clic derecho en 5 s para confirmar" -> "message.minepets.home.confirm";
            case "Volviendo a casa" -> "message.minepets.home.return";
            case "El hogar de esta mascota debe estar en el agua" -> "message.minepets.home.water";
            case "Mascota no disponible" -> "message.minepets.deed.unavailable";
            case "No es tu mascota" -> "message.minepets.deed.not_owner";
            case "Certificado vinculado: entrégaselo al nuevo dueño" -> "message.minepets.deed.bound";
            case "Certificado inválido o caducado" -> "message.minepets.deed.invalid";
            case "Entrega el certificado a otro jugador" -> "message.minepets.deed.self";
            case "Ahora es tu mascota" -> "message.minepets.tame.success";
            case "Está empezando a confiar en ti" -> "message.minepets.tame.trust";
            case "Ahora confía en ti" -> "message.minepets.tame.trusted";
            case "¡Has descubierto una mascota miniatura!" -> "message.minepets.tame.mini";
            case "Otro jugador está intentando domesticarlo" -> "message.minepets.tame.other";
            case "Espera a que termine de aparecer" -> "message.minepets.tame.wither_spawn";
            case "El límite de mini Withers del mundo está completo" -> "message.minepets.tame.wither_limit";
            case "Ahora es tu mascota; vuelve a usar el marcador para fijar su hogar" -> "message.minepets.tame.mount_claim";
            case "No puedes montar al cerdo ahora" -> "message.minepets.mount.failed";
            case "Motivación máxima" -> "message.minepets.donkey.max";
            case "¡Buen perro!" -> "message.minepets.dog.good";
            case "Juega y recompensa al perro para enseñarle trucos" -> "message.minepets.dog.practice";
            case "Recompensa al perro con comida" -> "message.minepets.dog.reward";
            case "Espera un momento antes de buscar otra vez" -> "message.minepets.dog.search_wait";
            case "Rastreo desactivado en servidores sin integración de permisos" -> "message.minepets.dog.search_disabled";
            case "Buscando..." -> "message.minepets.dog.searching";
            case "No ha encontrado ese objeto" -> "message.minepets.dog.not_found";
            case "No encuentra nada cerca" -> "message.minepets.water.not_found";
            case "Tu loro te avisa: poca vida" -> "message.minepets.parrot.low";
            case "El título debe ser el nombre de un jugador conectado y cercano" -> "message.minepets.parrot.recipient";
            case "Ya está transportando un libro" -> "message.minepets.parrot.busy";
            case "Tu loro ha devuelto el mensaje" -> "message.minepets.parrot.return";
            case "Te ha llegado un mensaje" -> "message.minepets.parrot.received";
            case "¡Mascota en estado crítico! Tienes 60 s para rescatarla" -> "message.minepets.critical.alert";
            case "Tu ajolote te ha ayudado" -> "message.minepets.axolotl.help";
            case "Mis mascotas" -> "message.minepets.selector.title";
            case "Estado crítico" -> "message.minepets.selector.critical";
            case "Otra dimensión" -> "message.minepets.selector.dimension";
            case "En recarga" -> "message.minepets.selector.cooldown";
            case "Página anterior" -> "message.minepets.selector.previous";
            case "Página siguiente" -> "message.minepets.selector.next";
            case "Actualizar" -> "message.minepets.selector.refresh";
            case "Miniatura" -> "message.minepets.selector.mini";
            case "La mascota está en otra dimensión" -> "message.minepets.summon.dimension";
            case "Espera a que termine la recarga (60 s)" -> "message.minepets.summon.cooldown";
            case "Ya hay una llamada pendiente" -> "message.minepets.summon.pending";
            case "Demasiadas llamadas simultáneas; inténtalo de nuevo" -> "message.minepets.summon.busy";
            case "La llamada se canceló: otra dimensión" -> "message.minepets.summon.cancel_dimension";
            case "No se pudo localizar la mascota original (puede estar en el hombro o en un cubo)" -> "message.minepets.summon.not_found";
            case "No se puede llamar a esta mascota ahora" -> "message.minepets.summon.denied";
            case "No hay un lugar seguro cerca de ti" -> "message.minepets.summon.safe";
            case "No se pudo trasladar la mascota" -> "message.minepets.summon.failed";
            case "Conducción automática activada" -> "message.minepets.road.on";
            case "Conducción automática desactivada" -> "message.minepets.road.off";
            case "Monta un animal compatible" -> "message.minepets.road.mount";
            case "No se detecta un camino delante" -> "message.minepets.road.none";
            case "Fin del camino o camino no seguro" -> "message.minepets.road.end";
            case "Siguiente desvío: izquierda" -> "message.minepets.road.left";
            case "Siguiente desvío: derecha" -> "message.minepets.road.right";
            case "Desvío seleccionado" -> "message.minepets.road.selected";
            default -> null;
        };
        return key==null?Component.literal(text):Component.translatable(key);
    }
}
