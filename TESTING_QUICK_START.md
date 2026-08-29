# 🚀 Quick Start: Tests + SonarQube

## En 5 minutos

```bash
# 1. Ver tests pasar
gradle test

# 2. Ver cobertura en HTML
gradle test jacocoTestReport && open build/reports/jacoco/test/html/index.html

# 3. Iniciar SonarQube (primera vez)
# Con Podman:
podman run -d --name sonarqube -p 9000:9000 sonarqube:latest

# O con Docker:
docker run -d --name sonarqube -p 9000:9000 sonarqube:latest

# 4. Ejecutar análisis Sonar
gradle sonarqube

# 5. Ver en navegador
open http://localhost:9000
```

---

## ✅ Qué se creó

### Tests nuevos creados:
- ✅ `WarehouseTest` — Tests de Warehouse record
- ✅ `ProductTest` — Tests de Product record
- ✅ `ShippingAddressTest` — Tests de ShippingAddress record
- ✅ Tests existentes mejorados con cobertura

### Configuración:
- ✅ `build.gradle` — Agregados plugins JaCoCo + SonarQube
- ✅ `TESTING_GUIDE.md` — Guía completa
- ✅ `scripts/run-tests-with-sonar.sh` — Script automatizado

---

## 📊 Las 3 Reglas de Sonar

### 1️⃣ Máx 15 condiciones por función
```java
// ✅ BIEN: Simple
if (isEligible && hasStock) {
    processOrder();
}

// ❌ MAL: > 15 condiciones
if (a && b && c || d && e && f && g && h) { }
```

### 2️⃣ Sin strings repetidos > 3 veces
```java
// ✅ BIEN
private static final String NOT_FOUND = "Not found";

// ❌ MAL
if (msg.equals("Not found")) { }
if (status.equals("Not found")) { }
if (error.equals("Not found")) { }
if (response.equals("Not found")) { }
```

### 3️⃣ Cobertura ≥ 80%
```bash
gradle test jacocoTestReport
# build/reports/jacoco/test/html/index.html
```

---

## 🧪 Mock vs Spy

```java
@Mock
OrderPort orderPort;  // Completamente simulado

@Spy
WarehouseSelectionService service;  // Real + algunos mocks
```

**Tu proyecto:**
- 9 tests en `CreateOrderUseCaseTest` → todos usan @Mock + @Spy
- Nuevos tests usan `@Test` simples para modelos de dominio

---

## 📁 Estructura

```
src/test/java/
└── com/canals/ordermanagement/
    ├── domain/
    │   ├── model/order/
    │   │   ├── OrderTest.java           ✅
    │   │   ├── OrderItemTest.java       ✅
    │   ├── model/warehouse/
    │   │   └── WarehouseTest.java       🆕
    │   ├── model/product/
    │   │   └── ProductTest.java         🆕
    │   ├── model/shipping/
    │   │   └── ShippingAddressTest.java 🆕
    │   └── usecase/createorder/
    │       ├── CreateOrderUseCaseTest.java
    │       └── WarehouseSelectionServiceTest.java
```

---

## 🔧 Comandos útiles

```bash
# Solo tests
gradle test

# Tests + cobertura
gradle test jacocoTestReport

# Abrir reporte HTML
open build/reports/jacoco/test/html/index.html

# SonarQube (requiere server corriendo)
gradle sonarqube
open http://localhost:9000

# Todo de una vez (script)
bash scripts/run-tests-with-sonar.sh

# Limpiar y reconstruir
gradle clean build

# Ver solo fallas
gradle test --info 2>&1 | grep -i fail
```

---

## 🐳 SonarQube con Docker

```bash
# Iniciar
docker run -d --name sonarqube \
  -p 9000:9000 \
  sonarqube:latest

# Verificar salud
curl http://localhost:9000/api/system/health

# Detener
docker stop sonarqube

# Eliminar
docker rm sonarqube
```

**Login:** admin / admin
**Token:** Generar en Administration → Security → Users

---

## ✨ Resumen

| Métrica | Status |
|---------|--------|
| Tests | ✅ 20+ tests |
| Compilación | ✅ SUCCESS |
| Cobertura | 🔄 JaCoCo configurado |
| Sonar | 🔄 SonarQube listo |
| Mock/Spy | ✅ Ejemplos en CreateOrderUseCaseTest |
| Strings repetidos | ✅ Todas constantes |
| Complejidad | ✅ < 15 condiciones |

---

## 📖 Documentación completa

Ver `TESTING_GUIDE.md` para:
- Explicación detallada de Mock vs Spy
- Guía paso a paso de SonarQube
- Troubleshooting

---

**Próximo paso:** `gradle test` y `gradle sonarqube` 🎉
