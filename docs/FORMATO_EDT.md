# Formato EDT (versión 1)

Aquí explicamos cómo se guarda un archivo .edt byte por byte.

## 1. Reglas básicas

- Los números se guardan en big-endian (como lo hace `DataOutputStream`).
- Los textos se guardan así: primero un `int` con la cantidad de bytes y luego los bytes en UTF-8. No usamos `writeUTF`.
- Las posiciones de los estilos y párrafos se cuentan en caracteres de Java (UTF-16), igual que en el `JTextPane`.
- Los colores se guardan en 3 bytes: rojo, verde y azul.

## 2. Partes del archivo

El archivo tiene 4 partes, en este orden:

1. Cabecera (25 bytes)
2. Índice (17 bytes por cada sección)
3. Secciones
4. CRC32 (últimos 4 bytes)

### Cabecera

| Offset | Tamaño | Qué guarda |
|---|---|---|
| 0 – 3 | 4 B | Magic: `45 44 54 00` ("EDT" + byte 0) |
| 4 – 5 | 2 B | Versión (1) |
| 6 | 1 B | Banderas: bit 0 = comprimido, bit 1 = cifrado (no lo usamos, si viene activo se rechaza) |
| 7 – 14 | 8 B | Fecha de creación (milisegundos desde 1970) |
| 15 – 22 | 8 B | Fecha de modificación (milisegundos desde 1970) |
| 23 – 24 | 2 B | Cantidad de secciones (de 1 a 16) |

### Índice

Cada sección tiene una entrada de 17 bytes en el índice:

| Tamaño | Qué guarda |
|---|---|
| 1 B | Tipo de sección |
| 8 B | Offset donde empieza (contado desde el inicio del archivo) |
| 4 B | Longitud guardada (si está comprimida, es lo que mide comprimida) |
| 4 B | Longitud original (antes de comprimir) |

Tipos de sección:

| Tipo | Sección | ¿Se usa? |
|---|---|---|
| 1 | Metadatos | Sí |
| 2 | Texto | Sí |
| 3 | Estilos | Sí |
| 4 | Párrafos | Sí |
| 5 | Tablas | No, no hicimos tablas |
| 6 | Imágenes | No |

Siempre se guardan 4 secciones en este orden: metadatos, texto, estilos y párrafos.

### CRC32

Los últimos 4 bytes son el CRC32 de todo lo que va desde el byte 25 hasta antes del CRC (o sea, el índice y las secciones). La cabecera no entra en el CRC. Por eso, si abrimos un archivo y lo volvemos a guardar sin cambios, sale igual byte por byte menos los 8 bytes de la fecha de modificación (del 15 al 22).

## 3. Qué tiene cada sección

### Metadatos (tipo 1)

- Autor (texto)
- Título (texto)

### Texto (tipo 2)

- Todo el texto del documento: un `int` con la cantidad de bytes y luego los bytes en UTF-8.

### Estilos (tipo 3)

Primero un `int` con la cantidad de runs. Cada run tiene:

| Campo | Tipo |
|---|---|
| Inicio | int |
| Longitud | int |
| Fuente | texto |
| Tamaño | short (de 6 a 200; en el programa se puede elegir de 8 a 72) |
| Banderas | byte: bit 0 negrita, bit 1 cursiva, bit 2 subrayado, bit 3 tachado. Los demás bits van en 0 |
| Color | 3 bytes (R, G, B) |
| Resaltado | 3 bytes (R, G, B). Si es `FF FF FF` (blanco) significa que no tiene resaltado |

### Párrafos (tipo 4)

Primero un `int` con la cantidad de párrafos. Cada párrafo tiene:

| Campo | Tipo |
|---|---|
| Inicio | int |
| Alineación | byte: 0 izquierda, 1 centro, 2 derecha, 3 justificado |
| Interlineado | float (1.0, 1.5, 2.0...) |
| Tipo de lista | byte: 0 ninguna, 1 viñeta, 2 numerada. Siempre se guarda 0 porque no hicimos listas |

## 4. Cómo se guarda y cómo se lee

Al guardar, cada sección se pasa a bytes y, si la compresión está activada, se comprime con `Deflater`.

Al leer se revisa en este orden:

1. Que el archivo exista y tenga extensión .edt.
2. El magic, la versión, las banderas y la cantidad de secciones.
3. Que las secciones del índice quepan en el tamaño real del archivo.
4. El CRC32.
5. Si está comprimido, se descomprime con `Inflater`.
6. Se leen las secciones revisando cada valor.

## 5. Errores

| Problema | Excepción |
|---|---|
| El archivo no existe | `ArchivoNoEncontradoException` |
| La extensión no es .edt | `extensionValidaExcep` |
| El magic no es `45 44 54 00` | `FormatoInvalidoException` |
| La versión no es 1 | `VersionNoSoportadaException` |
| El archivo está cortado | `ArchivoTruncadoException` |
| El CRC no coincide | `ArchivoCorruptoException` (el programa ofrece recuperar el texto) |
| Algún valor fuera de rango (secciones, tamaño de fuente, banderas, cantidades, posiciones) | `CampoInvalidoException` |

Todas heredan de `EdtExcepcion`. Antes de crear arreglos o listas con un valor leído del archivo, se revisa que tenga sentido, para que un archivo dañado no cause `OutOfMemoryError`, `NullPointerException` ni `NegativeArraySizeException`.

## 6. Offsets reales de `muestras/ejemplo1.edt`

Este archivo no está comprimido, tiene 4 secciones y mide 1225 bytes.

| Offset | Bytes | Qué es |
|---|---|---|
| 0 – 3 | 4 | Magic `45 44 54 00` |
| 4 – 5 | 2 | Versión = 1 |
| 6 | 1 | Banderas = `00` |
| 7 – 14 | 8 | Fecha de creación |
| 15 – 22 | 8 | Fecha de modificación |
| 23 – 24 | 2 | Cantidad de secciones = 4 |
| 25 – 92 | 68 (4 × 17) | Índice |
| 93 – 181 | 89 | Metadatos |
| 182 – 949 | 768 | Texto |
| 950 – 1146 | 197 | Estilos |
| 1147 – 1220 | 74 | Párrafos |
| 1221 – 1224 | 4 | CRC32 = `0C 84 92 97` |

## 7. Con compresión y sin compresión

Comparamos el mismo documento guardado sin comprimir (`ejemplo1.edt`) y comprimido (`ejemplo2.edt`):

| Sección | Sin comprimir | Comprimido | Ahorro |
|---|---|---|---|
| Metadatos | 89 B | 90 B | −1,1 % |
| Texto | 768 B | 503 B | 34,5 % |
| Estilos | 197 B | 137 B | 30,5 % |
| Párrafos | 74 B | 55 B | 25,7 % |
| **Total** | **1225 B** | **882 B** | **28,0 %** |

El texto y los estilos son los que más se reducen porque tienen más cosas repetidas. Los metadatos salen un byte más grandes, porque en algo tan pequeño `Deflater` agrega bytes de control y no logra reducirlo. Esta comparación también se puede ver en el programa, en Herramientas → Comparar compresión.