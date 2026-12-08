// Órdenes del robot de ZowiDesktop (`zowi::robot_commands`, `zowi::protocol`) por JNI. Etapa F1.3.
//
// Son funciones puras (sin estado), así que, a diferencia de los objetos del núcleo, se pueden llamar
// desde cualquier hilo. Devuelven el texto del cable (Latin-1) o null si la petición no existe en el
// núcleo; quien llama decide qué hacer entonces (NativeWireEncoder lo registra y usa el Kotlin).
// Los tamaños de los movimientos NO se pasan desde Kotlin: se usan los del núcleo, que es quien decide.
#include <jni.h>

#include <functional>
#include <string>
#include <unordered_map>

#include <zowi/protocol.h>
#include <zowi/robot_commands.h>

#include "jni_util.h"

namespace {

using zowi::MovementSpeed;
using MoveFn = std::function<std::string(MovementSpeed)>;

// Nombre (el de la función de Desktop, sin «command») -> orden. Tamaños por defecto del núcleo.
const std::unordered_map<std::string, MoveFn> &movements() {
    static const std::unordered_map<std::string, MoveFn> table = {
        {"WalkForward", [](MovementSpeed s) { return zowi::commandWalkForward(s); }},
        {"WalkBackward", [](MovementSpeed s) { return zowi::commandWalkBackward(s); }},
        {"TurnLeft", [](MovementSpeed s) { return zowi::commandTurnLeft(s); }},
        {"TurnRight", [](MovementSpeed s) { return zowi::commandTurnRight(s); }},
        {"MoonwalkerLeft", [](MovementSpeed s) { return zowi::commandMoonwalkerLeft(s); }},
        {"MoonwalkerRight", [](MovementSpeed s) { return zowi::commandMoonwalkerRight(s); }},
        {"UpDown", [](MovementSpeed s) { return zowi::commandUpDown(s); }},
        {"Swing", [](MovementSpeed s) { return zowi::commandSwing(s); }},
        {"CrusaitoForward", [](MovementSpeed s) { return zowi::commandCrusaitoForward(s); }},
        {"CrusaitoBackward", [](MovementSpeed s) { return zowi::commandCrusaitoBackward(s); }},
        {"Jump", [](MovementSpeed s) { return zowi::commandJump(s); }},
        {"FlappingLeft", [](MovementSpeed s) { return zowi::commandFlappingLeft(s); }},
        {"FlappingRight", [](MovementSpeed s) { return zowi::commandFlappingRight(s); }},
        {"TiptoeSwing", [](MovementSpeed s) { return zowi::commandTiptoeSwing(s); }},
        {"BendForward", [](MovementSpeed s) { return zowi::commandBendForward(s); }},
        {"BendBackward", [](MovementSpeed s) { return zowi::commandBendBackward(s); }},
        {"ShakeLegLeft", [](MovementSpeed s) { return zowi::commandShakeLegLeft(s); }},
        {"ShakeLegRight", [](MovementSpeed s) { return zowi::commandShakeLegRight(s); }},
        {"Jitter", [](MovementSpeed s) { return zowi::commandJitter(s); }},
        {"AscendingTurn", [](MovementSpeed s) { return zowi::commandAscendingTurn(s); }},
    };
    return table;
}

jstring wire(JNIEnv *e, const std::string &s) { return s.empty() ? nullptr : zowiWireToJava(e, s); }

} // namespace

#define CMD_FN(ret, name) extern "C" JNIEXPORT ret JNICALL Java_edu_millanet_zowi_nativecore_NativeCore_##name

CMD_FN(jstring, movement)(JNIEnv *env, jobject, jstring name, jint speedMs) {
    ZOWI_GUARD("movement", nullptr, {
        const auto &t = movements();
        auto it = t.find(zowiJavaToUtf8(env, name));
        if (it == t.end()) return nullptr;
        return wire(env, it->second(static_cast<MovementSpeed>(speedMs)));
    })
}

// Gestos: 0 = Happy ... 12 = Fail (el núcleo suma 1 para el protocolo).
CMD_FN(jstring, gesture)(JNIEnv *env, jobject, jint index) {
    ZOWI_GUARD("gesture", nullptr, {
        if (index < 0 || index > static_cast<int>(zowi::GestureId::Fail)) return nullptr;
        return wire(env, zowi::commandGesture(static_cast<zowi::GestureId>(index)));
    })
}

// Bocas por su `MouthId`; null si el núcleo no tiene ese número.
CMD_FN(jstring, mouthById)(JNIEnv *env, jobject, jint id) {
    ZOWI_GUARD("mouthById", nullptr, {
        if (zowi::mouthPatternForId(static_cast<zowi::MouthId>(id)) == 0 && id != static_cast<int>(zowi::MouthId::Zero))
            return nullptr;
        return wire(env, zowi::commandMouthById(static_cast<zowi::MouthId>(id)));
    })
}

// Boca dibujada a mano: "0101..." (hasta 32 dígitos). null si no es un patrón válido.
CMD_FN(jstring, mouthFromBinary)(JNIEnv *env, jobject, jstring bits) {
    ZOWI_GUARD("mouthFromBinary", nullptr, {
        std::string cmd;
        if (!zowi::commandMouthFromBinary(zowiJavaToUtf8(env, bits), cmd)) return nullptr;
        return wire(env, cmd);
    })
}

CMD_FN(jstring, stop)(JNIEnv *env, jobject) { ZOWI_GUARD("stop", nullptr, { return wire(env, zowi::commandStop()); }) }

CMD_FN(jstring, tone)(JNIEnv *env, jobject, jint hz, jint ms) {
    ZOWI_GUARD("tone", nullptr, { return wire(env, zowi::commandTone(hz, ms)); })
}

CMD_FN(jstring, setTrims)(JNIEnv *env, jobject, jint yl, jint yr, jint rl, jint rr) {
    ZOWI_GUARD("setTrims", nullptr, { return wire(env, zowi::commandSetTrims(yl, yr, rl, rr)); })
}

CMD_FN(jstring, servoAt)(JNIEnv *env, jobject, jint yl, jint yr, jint rl, jint rr) {
    ZOWI_GUARD("servoAt", nullptr, { return wire(env, zowi::commandServoAt(yl, yr, rl, rr)); })
}
