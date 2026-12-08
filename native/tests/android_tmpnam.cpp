// Solo para los tests del núcleo en Android: tmpnam() de bionic devuelve siempre "/tmp/...", que no
// existe ni se puede escribir. Se redirige a $TMPDIR (o a /data/local/tmp) con -Wl,--wrap=tmpnam.
#include <atomic>
#include <cstdio>
#include <cstdlib>
#include <unistd.h>

extern "C" char *__wrap_tmpnam(char *buf) {
    static char fallback[512];
    static std::atomic<unsigned> counter{0};
    char *out = buf ? buf : fallback;
    const char *dir = std::getenv("TMPDIR");
    std::snprintf(out, 512, "%s/zowi_tmp_%d_%u", (dir && *dir) ? dir : "/data/local/tmp",
                  static_cast<int>(getpid()), counter.fetch_add(1));
    return out;
}
