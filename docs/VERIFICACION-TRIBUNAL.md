# Verificación ejecutada — V3 (2026-11-24)

Máquina: macOS (Apple Silicon). Toolchain: Java 17.0.14, Maven 3.9.16.

## 1. Suite unitaria real (antes había 6 placeholders `assertTrue(true)`)

```bash
cd "V3 - reachability-tree"
mvn test
```

Salida literal:

```
[INFO] Running algorithm.ImprovedOmegaDetectionTest
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.182 s
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

Los 11 tests ejercitan código real: `OmegaDetector.applyOmega` (marca ω solo con
crecimiento estricto de una plaza y T habilitada en todos los ancestros; no marca
sin crecimiento, con <3 ancestros o con sensibilización rota), `Node.getOmegaPlaces`
(cubrimiento, decremento, igualdad), `Node.setOmegas`/`propagateOmegas` (no mutan la
entrada), `PetriNet` (habilitación, ω = -1 satisface consumos, `fromJson` de
`data/test_1/net1.json` con 6 plazas/6 transiciones) y `TransitionUtils` (lotes).

## 2. Prueba del generador S3PR (path corregido el 2026-11-24)

```bash
python3 src/scripts/tests/test_generate_net.py
```

```
Test passed: generated net matches net_1.json
```

Antes fallaba con `FileNotFoundError: net_1.json` porque usaba rutas relativas al
cwd; ahora resuelve `generate_net.py` y `data/net_1.json` desde el archivo del test.

## 3. Prueba de humo de la CLI (extremo a extremo)

```bash
mvn -q package -DskipTests
python3 scripts/smoke_v3.py
```

Salida literal:

```
PASS ciclo acotado: hilos=1, --omega=False, 3 vectores y 2 enlaces
PASS ciclo acotado: hilos=1, --omega=True, 3 vectores y 2 enlaces
PASS ciclo acotado: hilos=4, --omega=False, 3 vectores y 2 enlaces
PASS ciclo acotado: hilos=4, --omega=True, 3 vectores y 2 enlaces
PASS: entrada inexistente devuelve error
LÍMITE: --omega en una red acotada no prueba el soporte de redes no acotadas
```

## Límites declarados

`--omega` no habilita la detección/propagación comentada en el flujo principal; el
control `omega_fixture` agotó 10 s en la campaña documentada. Nada de esto valida
redes no acotadas ni mide rendimiento.
