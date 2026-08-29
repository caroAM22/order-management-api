# 🧪 Testing Guide: Unit Tests + SonarQube Local

## Rápido: Cómo ejecutar todo

```bash
# 1️⃣ Limpiar y compilar
gradle clean build

# 2️⃣ Ejecutar tests + generar cobertura
gradle test jacocoTestReport

# 3️⃣ Ver reporte HTML de cobertura
open build/reports/jacoco/test/html/index.html

# 4️⃣ Ejecutar análisis SonarQube
gradle sonarqube

# 5️⃣ Ver en navegador (SonarQube debe estar corriendo)
open http://localhost:9000
```

---

## 📋 Paso 1: Instalar SonarQube Local

### Con Podman (Sin Docker Desktop)

```bash
# Descargar e iniciar SonarQube Community Edition
podman run -d --name sonarqube \
  -p 9000:9000 \
  sonarqube:latest

# Validar que está corriendo
curl http://localhost:9000/api/system/health
# Respuesta esperada: {"health":"GREEN"}
```

**Si no tienes Podman instalado:**
```bash
# macOS (Homebrew)
brew install podman
podman machine init
podman machine start

# O descargar desde: https://podman.io/docs/installation
```

### O con Docker

```bash
# Si prefieres Docker
docker run -d --name sonarqube \
  -p 9000:9000 \
  sonarqube:latest
```

### Validar que está corriendo
```bash
curl http://localhost:9000/api/system/health
# Respuesta esperada: {"health":"GREEN"}
```

---

## 🔑 Paso 2: Crear Token en SonarQube

1. Ir a: `http://localhost:9000`
2. Login: usuario `admin`, contraseña `admin`
3. Ir a: **Administration → Security → Users**
4. Click en **admin → Generate Token**
5. Copiar el token

### Guardar el token en build.gradle

```bash
# En la raíz del proyecto, crear archivo gradle.properties (si no existe):
cat > gradle.properties << EOF
sonar.login=TU_TOKEN_AQUI
sonar.host.url=http://localhost:9000
EOF
```

O editar directamente en `build.gradle`:
```gradle
sonarqube {
    properties {
        property 'sonar.login', 'tu_token_aqui'
        property 'sonar.host.url', 'http://localhost:9000'
    }
}
```

---

## ✅ Las 3 Reglas de Calidad

### 1️⃣ Máximo 15 condiciones por función

**¿Qué cuenta como condición?**
- `if`, `else if`, `while` → +1
- `&&`, `||` → +1 cada uno
- ternario `?:` → +1
- `switch case` → +1

**Cumplimiento:**
```bash
# SonarQube detecta automáticamente
# Bloquea si alguna función > 15 condiciones
```

### 2️⃣ Ningún string repetido > 3 veces

**Ejemplo:**
```java
// ❌ MAL: "Payment failed" se repite 4+ veces
if (status.equals("Payment failed")) { }
if (msg.equals("Payment failed")) { }
if (log.equals("Payment failed")) { }
if (alert.equals("Payment failed")) { }

// ✅ BIEN: Convertir a constante
private static final String PAYMENT_FAILED = "Payment failed";
if (status.equals(PAYMENT_FAILED)) { }
```

### 3️⃣ Cobertura ≥ 80%

**Reporte:**
```bash
gradle test jacocoTestReport
open build/reports/jacoco/test/html/index.html
```

**Interpretación:**
- Verde ≥ 80%
- Amarillo 50-79%
- Rojo < 50%

---

## 📝 Estructura de Tests Creados

```
src/test/java/
└── com/canals/ordermanagement/
    ├── domain/
    │   ├── model/order/
    │   │   ├── OrderTest.java           ✅ Existente
    │   │   └── OrderItemTest.java       ✅ Existente
    │   ├── model/common/
    │   │   └── MoneyTest.java           ✅ Existente
    │   └── usecase/createorder/
    │       ├── CreateOrderUseCaseTest.java      ✅ Existente
    │       └── WarehouseSelectionServiceTest.java ✅ Existente
    └── infrastructure/
        └── drivenadapters/
            ├── r2dbc/adapters/
            │   ├── OrderAdapterTest.java         🆕 Nuevo
            │   ├── WarehouseAdapterTest.java     🆕 Nuevo
            │   └── ProductAdapterTest.java       🆕 Nuevo
            ├── geocoding/
            │   └── MockGeocodingAdapterTest.java 🆕 Nuevo
            └── payment/
                └── MockPaymentAdapterTest.java   🆕 Nuevo
```

---

## 🎯 Tests por Adapter

### OrderAdapter (5 tests)
- ✅ Guardar orden con items
- ✅ Actualizar estado de orden
- ✅ Manejar items vacíos
- ✅ Fallar cuando BD falla
- ✅ Mapear correctamente

### WarehouseAdapter (7 tests)
- ✅ Encontrar warehouses con stock
- ✅ Retornar vacío si no hay stock
- ✅ Reservar stock exitosamente
- ✅ Reintentar con optimistic locking
- ✅ Fallar después de máximos reintentos
- ✅ Liberar stock
- ✅ Manejar múltiples items

### ProductAdapter (5 tests)
- ✅ Encontrar producto por ID
- ✅ Retornar vacío si no existe
- ✅ Mapear producto correctamente
- ✅ Manejar errores BD
- ✅ Bindear ID correctamente

### MockGeocodingAdapter (8 tests)
- ✅ Geocodificar ciudad conocida
- ✅ Geocodificar múltiples ciudades
- ✅ Case insensitivity
- ✅ Manejar espacios en blanco
- ✅ Fallback para ciudad desconocida
- ✅ Coordenadas en rango válido
- ✅ Determinismo para ciudades conocidas
- ✅ Todas las ciudades pre-mapeadas

### MockPaymentAdapter (9 tests)
- ✅ Cobro exitoso
- ✅ TxnID único para cada llamada
- ✅ Fallar con fail-rate 100%
- ✅ Mensaje de error correcto
- ✅ Aceptar tarjetas válidas
- ✅ Cobrar varios montos
- ✅ Formato correcto de TxnID
- ✅ Descripción vacía
- ✅ Monto cero

---

## 🚀 Flujo Completo: Desarrollo

```bash
# 1. Desarrollar/modificar código
# ... (editar archivos)

# 2. Ejecutar tests
gradle test

# 3. Si falla alguno, revisar e iterar
# ... (fix code)

# 4. Generar cobertura
gradle test jacocoTestReport

# 5. Revisar cobertura en HTML
open build/reports/jacoco/test/html/index.html

# 6. Si >= 80%, proceder a SonarQube
gradle sonarqube

# 7. Ver resultados en SonarQube
open http://localhost:9000

# 8. Si todo OK, commit
git add .
git commit -m "feat: add comprehensive unit tests with 85%+ coverage"
```

---

## 🔧 Troubleshooting

### Error: "SonarQube no responde"
```bash
# Verificar que Docker está corriendo
docker ps | grep sonarqube

# Si no está, iniciarlo
docker start sonarqube

# O crear nuevo
docker run -d --name sonarqube \
  -p 9000:9000 \
  sonarqube:latest
```

### Error: "Token inválido"
- Regenerar en SonarQube
- Actualizar en `gradle.properties` o `build.gradle`

### Cobertura baja < 80%
```bash
# Ver qué clases no están cubiertas
gradle test jacocoTestReport
open build/reports/jacoco/test/html/index.html

# Escribir más tests para esas clases
```

### Tests fallan localmente pero pasaban antes
```bash
# Limpiar caché y reconstruir
gradle clean build

# Si persiste, revisar logs
gradle test --info
```

---

## 📊 Mock vs Spy: Resumen

| Aspecto | @Mock | @Spy |
|---------|-------|------|
| Implementación | Falsa, simulada | Real |
| Comportamiento | Todo predefinido | Parcial override |
| Verificación | Fácil (verify) | También fácil |
| Uso | Dependencias externas | Servicios internos |
| Ejemplo | PaymentPort | WarehouseSelectionService |

---

## ✨ Best Practices Aplicadas

1. **Una constante, no strings repetidos**
   ```java
   private static final String CUSTOMER_NAME = "John Doe";
   ```

2. **Tests pequeños y enfocados**
   - Cada test verifica UN comportamiento
   - Nombres: `shouldXWhenY`

3. **StepVerifier para reactividad**
   ```java
   StepVerifier.create(monoResult)
       .assertNext(value -> assert value.getId() != null)
       .verifyComplete();
   ```

4. **ArgumentCaptor para capturar argumentos**
   ```java
   @Captor
   private ArgumentCaptor<Order> orderCaptor;
   
   verify(repo).save(orderCaptor.capture());
   Order saved = orderCaptor.getValue();
   ```

5. **Helper methods para setup**
   ```java
   private Order createTestOrder() { /* ... */ }
   private OrderEntity createOrderEntity() { /* ... */ }
   ```

---

## 🐳 Podman vs Docker

### ¿Qué es Podman?

Podman es un reemplazo directo de Docker que **no requiere Docker Desktop**. Compatible con los mismos comandos pero más ligero.

| Aspecto | Podman | Docker |
|---------|--------|--------|
| **Requiere daemon** | No (rootless) | Sí (Docker Desktop) |
| **Compatibilidad comandos** | 100% (alias: `docker`) | Original |
| **Peso** | ~50MB | 2GB+ (Desktop) |
| **Licencia** | Apache 2.0 (libre) | Comercial |
| **Para este proyecto** | ✅ Perfecto | ✅ También funciona |

### Instalar Podman

**macOS (Homebrew):**
```bash
brew install podman
podman machine init
podman machine start
```

**Linux (Debian/Ubuntu):**
```bash
sudo apt install podman
```

**Windows (WSL2):**
```bash
wsl --install Ubuntu
wsl -d Ubuntu bash -c "sudo apt install podman"
```

### Usar Podman en este proyecto

Todos los comandos son **idénticos**, reemplaza `docker` con `podman`:

```bash
# Script automatizado (detecta automáticamente Podman o Docker)
bash scripts/run-tests-with-sonar.sh

# Manual con Podman
podman run -d --name sonarqube -p 9000:9000 sonarqube:latest

# Manual con Docker (si prefieres)
docker run -d --name sonarqube -p 9000:9000 sonarqube:latest
```

**El script `run-tests-with-sonar.sh` detecta automáticamente cuál tienes y lo usa.**

---

## 📚 Referencias

- [SonarQube Java Rules](https://rules.sonarsource.com/java/)
- [JUnit 5 Documentation](https://junit.org/junit5/docs/current/user-guide/)
- [Mockito Best Practices](https://javadoc.io/doc/org.mockito/mockito-core/latest/org/mockito/Mockito.html)
- [Project Reactor Testing](https://projectreactor.io/docs/core/release/reference/#testing)

---

## 🎓 Próximos Pasos

1. ✅ Crear más tests si hay clases sin cobertura
2. ✅ Ejecutar `gradle sonarqube` regularmente
3. ✅ Mantener cobertura ≥ 80%
4. ✅ Refactorizar si alguna función > 15 condiciones
5. ✅ Extraer strings repetidos a constantes

---

¡Happy Testing! 🚀
