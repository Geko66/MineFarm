# MineFarm — Farm Builder (constructor de granjas)

Mod de Minecraft Java **1.21.1** para **Fabric** y **NeoForge** que construye automáticamente granjas de farmeo.
Eliges la granja en un libro, ves una vista previa en fantasma y los **minions constructores** la levantan bloque a
bloque con los materiales de tu cofre. Puedes añadir **granjas propias con datapacks** ([cómo](docs/DATAPACKS.md)).

![Todas las granjas](docs/img/00_todas.jpg)

📖 **[Guía de granjas con fotos y explicaciones](docs/GUIA.md)**: cómo se construye y cómo funciona cada una.

| Menú del libro | Vista previa | Minion construyendo |
|---|---|---|
| ![Libro de granjas](docs/img/libro_de_granjas.jpg) | ![Vista previa](docs/img/vista_previa.jpg) | ![Minion](docs/img/minion_construyendo.jpg) |

## Cómo se juega (supervivencia)
1. Fabrica un **Libro de granjas** (libro + redstone + lingote de hierro), un **Constructor de granjas** (hierro, pistón,
   redstone, mesa de trabajo, observador) y un **Cofre de obra** (4 tablas, 4 lingotes de hierro y un cofre).
2. **Clic derecho al aire con el libro**: menú con todas las granjas y sus tamaños (pequeña / mediana / grande), con
   producción por hora, dónde construirla, materiales y mobs necesarios. Elige una y pulsa **Elegir**.
3. Coloca el constructor y haz **clic derecho sobre él con el libro**: la granja queda asignada y crece **hacia donde
   miras**. Agachado + clic derecho: materiales y contorno de la granja con partículas.
4. Aparece la **vista previa**: la granja en fantasma (bloques azulados translúcidos) y un letrero encima del constructor
   con el progreso y lo que falta.
5. Pon el **cofre de obra** pegado al constructor con los materiales. Los **minions** salen volando, llevan cada bloque
   hasta su sitio y lo colocan; el fantasma se va rellenando. Trabajan **1 minion en las pequeñas, 2 en las medianas y
   3 en las grandes**: vuelan a la vez, pero los bloques se colocan siempre en el orden del plan.
   - El **agua** no se gasta (es renovable): basta con tener un cubo de agua en el cofre. La **lava** sí se gasta.
   - **Mobs** (aldeanos, zombi, gallinas, endermite): tráelos a menos de 8 bloques del constructor y se colocan solos.
6. Al terminar, los minions desaparecen y el constructor te devuelve su bloque. En **creativo** la obra es instantánea,
   sin minions, y los mobs aparecen solos.

## Granjas propias (datapacks)
Cada granja es un JSON en `data/<espacio>/farmbuilder/farms/` de un datapack: nombre, dimensión, tamaños y, para cada
tamaño, una paleta de caracteres y las capas de abajo arriba. Tras `/reload` aparece en el menú del libro (marcada con ✦)
y se construye igual que las incluidas. El servidor la manda a los jugadores: los clientes no necesitan el datapack.
Formato, límites y un ejemplo listo para copiar: **[docs/DATAPACKS.md](docs/DATAPACKS.md)**.

Seguridad: el constructor **nunca destruye entidades de bloque** (cofres, hornos…) ni bloques más duros que el hierro.
Si los hay en la zona, rechaza la obra e indica dónde están.

## Granjas incluidas
Producción estimada por hora. Cultivos: calculada con la mecánica de ticks aleatorios (randomTickSpeed 3).
Mobs con aparición natural: **orientativa**. Depende mucho del entorno y no se puede medir en las pruebas (ver más abajo).

| Granja | Dónde | Pequeña | Mediana | Grande |
|---|---|---|---|---|
| Caña de azúcar | Mundo normal | 7 col. · ~23/h | 15 col. · ~50/h | 31 col. · ~100/h |
| Sandías | Mundo normal | 6 tallos · ~60/h | 12 · ~120/h | 24 · ~240/h |
| Calabazas | Mundo normal | 6 tallos · ~60/h | 12 · ~120/h | 24 · ~240/h |
| Kelp | Mundo normal | 8 plantas · ~60/h | 16 · ~120/h | 32 · ~240/h |
| Bambú | Al aire libre | — | 12 col. · ~200/h | 24 col. · ~400/h |
| Asador de pollo | Cualquiera | 8 gallinas · ~9 pollos asados/h | 16 · ~18/h | 32 · ~36/h |
| Hierro | Mundo normal, lejos de aldeas | 1 módulo · ~200-250/h | 2 · ~400-500/h | 4 · ~800-1.000/h |
| Torre de monstruos | Mundo normal | 1 capa · orient. 300-600/h | 2 · 600-1.200/h | 4 · 1.200-2.400/h |
| Oro (piglins zombis) | Nether (mejor en el techo) | 17×17 · orient. ~1.000/h | 33×33 · ~3.500/h | 47×47 · ~7.000/h |
| Endermans | End, islas exteriores | 17×17 · orient. ~500/h | 33×33 · ~1.800/h | 49×49 · ~4.000/h |
| Zanahorias / patatas con granjero | Mundo normal | 1 campo · ~50/h | 2 · ~100/h | 4 · ~200/h |
| Trigo con granjero | Mundo normal | 1 campo · ~29/h + polvo de hueso | 2 · ~58/h | 4 · ~115/h |
| Criadero de aldeanos | Mundo normal | — | orient. ~2 aldeanos/h | — |

### Cómo funciona cada una (mecánicas comprobadas en el código de 1.21.1)
- **Caña / sandía / calabaza:** observador + pistón; la cosecha cae sobre **barro** (14/16 de alto) y **tierra de cultivo**
  (15/16), que las tolvas de debajo recogen a través del bloque.
- **Kelp:** el observador mira la **base** (pasa de "cabeza" a "tallo" al crecer) y el pistón corta lo de encima. Al cortar,
  la base vuelve a ser cabeza con una edad al azar de 0 a 24, así que nunca se atasca. El pistón empuja lo cortado a una fila de agua
  tapada con tolvas debajo. (No sirve una corriente por encima: el agua que fluye sobre agua no se extiende).
- **Bambú:** el observador de arriba ve el bambú a 10 de alto, y una torre de observadores pasa el pulso al pistón, que rompe el
  2.º bloque. A 10 de alto siempre llega: el bambú solo puede dejar de crecer a partir de 11.
- **Asador de pollo:** gallinas sobre tolvas → huevos → dispensador con reloj de observadores → criadero con losas y lava encima:
  los pollitos caben y, al crecer, tocan la lava y caen asados a las tolvas.
- **Hierro:** 3 aldeanos con cama y un zombi entre vallas (la visión pasa por encima de 1,5; el cristal la bloquea).
  Un aldeano solo pide un gólem si ha dormido en el último día. Y con el zombi a la vista **no se acuestan nunca**,
  porque el pánico manda sobre el descanso. Por eso hay una **persiana nocturna**: detector de luz invertido + pistón pegajoso
  que tapa la visión de noche. El gólem aparece en la plataforma (el cristal impide que lo haga en otros sitios),
  el agua lo lleva al pozo y muere en lava sostenida por carteles, a más de 16 bloques de los aldeanos.
  Los módulos van separados 32 bloques para no bloquearse entre sí.
- **Torre de monstruos:** capas oscuras con franjas de 1 de ancho y trampillas abiertas ("truco de la trampilla"). Las arañas
  no caben al aparecer. El agua las arrastra a un pozo de 30 bloques: la caída mata a todo, brujas incluidas.
- **Oro:** suelo de **magma** (solo aparecen mobs inmunes al fuego). El cebo es un **huevo de tortuga** en lo alto de un poste.
  Lo detectan desde 24 bloques, pero no pueden romperlo desde el anillo. Anillo de 2 de ancho con trampillas y caída de 28 bloques.
- **Endermans:** cebo de **endermite en una vagoneta** sobre una columna, por encima del alcance de los endermans
  (lo ven, pero no lo tocan). Anillo de trampillas y caída de 46 bloques (tienen 40 de vida y se teletransportan si sobreviven).

- **Cultivos con granjero:** campo de 5×5 alrededor del compostador sobre tolvas (la tierra de cultivo mide 15/16).
  El granjero recoge todo lo que tiene a 1 bloque si le cabe, así que llega con 7 de sus 8 huecos ocupados por 1 pan y el
  octavo lleno de semilla: solo recoge lo justo para replantar y la cosecha cae a las tolvas. En la de trigo, el
  compostador le deja siempre 10 semillas y el resto sale como polvo de hueso.
- **Criadero:** granjero + 2 aldeanos + 6 camas (3 libres para bebés). El granjero reparte comida cuando le sobra y los
  otros crían si hay cama libre. Todo el borde del recinto está abierto con 1,5 de alto: un bebé (0,975) cae al foso
  que lo rodea y no puede volver; un adulto (1,95) no cabe. Esa noche, el bebé no puede llegar a su cama durante 1 minuto,
  así que la suelta y el criadero sigue.

## Pruebas dentro del juego (GameTest)
```
gradlew :fabric:runGametest
```
Arranca un servidor sin ventana y ejecuta 19 pruebas:
- **Cultivos (caña, sandía, calabaza girada al este, kelp en dos rondas, bambú):** el constructor levanta la granja,
  se simula el crecimiento igual que lo hace el juego y se comprueba la cosecha en el cofre.
- **Asador de pollo:** se aceleran la puesta y el crecimiento, y tiene que salir pollo asado.
- **Hierro:** de noche los 3 aldeanos tienen que dormir; de día, ver al zombi, pedir un gólem y que el hierro llegue al cofre.
- **Oro, endermans y torre:** GameTest no tiene jugadores, así que no hay aparición natural. Se generan mobs en la plataforma
  y se comprueba la cadena entera: cebo, caída, muerte y botín. También que el huevo / el endermite siguen intactos.
- **Granjero (zanahoria y trigo):** cultivos maduros; el granjero cosecha, replanta y la cosecha llega al cofre.
- **Criadero:** los adultos crían, el bebé cae al foso y esa noche suelta su cama.
- **Supervivencia:** los minions construyen la granja desde el cofre de obra, gastan exactamente la lista de materiales
  (no el cubo de agua) y desaparecen al terminar. Pequeña con 1 minion; mediana con 2 trabajando a la vez (comprobado
  bloque a bloque contra la plantilla); y una granja de datapack mediana.
- **Datapacks:** la granja del datapack de pruebas se carga, sale en el catálogo y se construye girada al este; el lector
  rechaza con un mensaje claro los JSON mal hechos y los bloques prohibidos (bloques de comandos, piedra base, generadores).
- **Catálogo:** los 39 tamaños incluidos (y los de datapacks) generan plantilla, plan y lista de materiales válidos.

Resultado actual: **15/15 en 5 rondas seguidas**. Las pruebas están en `fabric/src/gametest` y no se incluyen en el JAR.

**NeoForge dentro del juego:** el escaparate (`gradlew :neoforge:runShowcase`, el mismo que en Fabric) abre un cliente
NeoForge real, construye las 13 granjas con el constructor y el minion, dibuja la vista previa, abre el menú del libro y
comprueba el paquete de red (el cliente elige una granja y el servidor la guarda en el libro). Las GameTest automáticas
solo se ejecutan en Fabric.

**Qué NO está medido:** los ritmos de aparición natural (hierro aparte, que sí se prueba con la mecánica real).

## Arquitectura
```
common/    código y recursos compartidos (solo clases vanilla, mapeos oficiales de Mojang)
  farm/FarmTemplate     plantilla en coordenadas locales (mirando al norte)
  farm/FarmTemplates    catálogo: tipos de granja y sus tamaños (incluidas + datapacks), minions por tamaño
  farm/FarmJson         lector de granjas en JSON (formato en docs/DATAPACKS.md) con límites y bloques prohibidos
  farm/FarmDataLoader   recarga de datapacks (/reload) y paquete para los clientes
  farm/design/          diseños: CropFarms, AnimalFarms, MobFarms (+ Parts: estados de bloque)
  farm/FarmPlan         giro, plan de obra (despejar → macizos → frágiles → mobs), materiales
  farm/FarmEntities     mobs de la granja: se generan (creativo) o se capturan cerca del constructor
  block/                constructor (+ obra con varios minions en orden y sincronización) y cofre de obra
  entity/MinionEntity   minion constructor (vuela con el bloque hasta su sitio)
  item/FarmBookItem     libro de granjas: elegir granja, asignarla al constructor, info y contorno
  network/              elección del libro (cliente → servidor) y granjas de datapacks (servidor → cliente)
  client/               menú del libro, vista previa fantasma + letrero, modelo y renderizador del minion
common/src/showcase/    escaparate común a los dos cargadores (fotos de la guía)
fabric/    puntos de entrada Fabric (Loom) + pruebas GameTest + escaparate
neoforge/  puntos de entrada NeoForge (ModDevGradle) + escaparate
tools/gen_textures.py   texturas (sin dependencias)
tools/gen_resources.py  textos en/es, ritmos, modelos y recetas
tools/gen_guide.py      docs/GUIA.md y docs/img a partir del escaparate (necesita Pillow)
```

## Compilar
Requiere JDK 21. La primera vez Gradle descarga Minecraft, los mapeos y las dependencias (~1–2 GB en `~/.gradle`).
```
gradlew build
```
Resultado: `fabric/build/libs/farmbuilder-fabric-1.21.1-0.5.0.jar` y `neoforge/build/libs/farmbuilder-neoforge-1.21.1-0.5.0.jar`.

## Versiones (verificadas en los Maven oficiales el 2026-11-30)
Fabric Loader 0.20.1 · Fabric API 0.116.18+1.21.1 · Loom 1.17.21 (última que funciona con Java 21) · NeoForge 21.1.268 · ModDevGradle 2.0.149.

## Hoja de ruta
- **v0.5 (hecho):** granjas propias en JSON con datapacks y varios minions a la vez en las granjas medianas y grandes.
- **Siguiente:** probar con servidor dedicado y cliente separados; medir los ritmos de aparición natural con un jugador.
