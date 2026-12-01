# Guía de granjas

Fotos tomadas en el juego (herramienta `gradlew :fabric:runShowcase`, que construye todas las granjas en un mundo plano). Cada granja tiene una **vista exterior** y un **corte** por la mitad que enseña el mecanismo.

![Todas las granjas](img/00_todas.jpg)

## Cómo se construye cualquier granja

Hacen falta tres cosas, todas con recetas de supervivencia:

| Objeto | Receta | Para qué |
|---|---|---|
| **Libro de granjas** | libro + redstone + lingote de hierro (sin forma) | Elegir granja y tamaño |
| **Constructor de granjas** | hierro, pistón, redstone, mesa de trabajo y observador | Dónde se construye; trae al minion |
| **Cofre de obra** | 4 tablas, 4 lingotes de hierro y un cofre | 54 huecos para los materiales |

1. **Clic derecho al aire con el libro**: se abre el menú con todas las granjas. Para cada una muestra sus tamaños, su producción por hora, dónde construirla, la lista de materiales y los mobs que hay que traer. Elige una y pulsa **Elegir**.
2. **Coloca el constructor** en el suelo y haz **clic derecho sobre él con el libro**: la granja queda asignada y crece hacia donde miras. Agachado + clic derecho muestra los materiales y dibuja el contorno con partículas.
3. Aparece la **vista previa**: la granja entera en fantasma (bloques azulados translúcidos) y, encima del constructor, un letrero con el progreso y lo que falta.
4. Pon el **cofre de obra** pegado al constructor y llénalo con los materiales. El **minion constructor** sale volando, lleva cada bloque en la mano hasta su sitio y lo coloca; el fantasma se va rellenando.
5. Si la granja necesita mobs (aldeanos, zombi, gallinas, endermite), tráelos a menos de 8 bloques del constructor: el minion los coloca. Al terminar, el minion desaparece y el constructor te devuelve su bloque.

En **creativo** la obra es instantánea, sin minion, y los mobs aparecen solos.

| Menú del libro | Vista previa (sin materiales todavía) | Minion construyendo |
|---|---|---|
| ![Libro de granjas](img/libro_de_granjas.jpg) | ![Vista previa](img/vista_previa.jpg) | ![Minion](img/minion_construyendo.jpg) |

## Índice

- [Granja de caña de azúcar](#granja-de-caña-de-azúcar)
- [Granja de sandías](#granja-de-sandías)
- [Granja de calabazas](#granja-de-calabazas)
- [Granja de kelp](#granja-de-kelp)
- [Granja de bambú](#granja-de-bambú)
- [Asador de pollo](#asador-de-pollo)
- [Granja de zanahorias (aldeano granjero)](#granja-de-zanahorias-aldeano-granjero)
- [Granja de patatas (aldeano granjero)](#granja-de-patatas-aldeano-granjero)
- [Granja de trigo (aldeano granjero)](#granja-de-trigo-aldeano-granjero)
- [Criadero de aldeanos](#criadero-de-aldeanos)
- [Granja de hierro](#granja-de-hierro)
- [Torre de monstruos](#torre-de-monstruos)
- [Granja de oro (piglins zombis)](#granja-de-oro-piglins-zombis)
- [Granja de endermans](#granja-de-endermans)

## Granja de caña de azúcar

**Produce:** Caña de azúcar sin parar.  
**Dónde:** En cualquier lugar del mundo normal.  
**Cómo:** elígela en el **Libro de granjas** y asígnala a un constructor.

| Vista exterior | Corte (mecanismo) |
|---|---|
| ![Granja de caña de azúcar](img/sugar_cane_small_exterior.jpg) | ![Corte](img/sugar_cane_small_corte.jpg) |

### Cómo funciona

- La caña crece sobre **barro**, con agua al lado.
- Un **observador** vigila la altura del 3.er bloque. Cuando la caña llega ahí, el **pistón** rompe el 2.º bloque; la base queda y vuelve a crecer.
- El observador vigila otra altura distinta a la del pistón, así que no se forma un reloj.
- Lo que cae al agua o sobre el barro lo recogen las **tolvas** de debajo: el barro solo mide 14/16 y las tolvas recogen a través de él. Todo acaba en el cofre.

> **Consejo:** El canal de agua no se gasta: basta con tener un cubo de agua en el cofre del constructor.

### Tamaños

| Tamaño | Medidas (ancho × alto × fondo) | Producción estimada |
|---|---|---|
| pequeña | 10 × 6 × 5 | ~23 cañas/h (7 columnas) |
| mediana | 18 × 6 × 5 | ~50 cañas/h (15 columnas) |
| grande | 34 × 6 × 5 | ~100 cañas/h (31 columnas) |

### Materiales (pequeña)

| Material | Cantidad |
|---|---|
| Ladrillos de piedra | 162 |
| Tolva | 15 |
| Cofre | 1 |
| Barro | 7 |
| Cristal | 39 |
| Caña de azúcar | 7 |
| Pistón | 7 |
| Observador | 7 |
| Polvo de redstone | 7 |
| Cubo con agua | 1 |

[↑ Índice](#índice)

## Granja de sandías

**Produce:** Sandías.  
**Dónde:** En cualquier lugar del mundo normal.  
**Cómo:** elígela en el **Libro de granjas** y asígnala a un constructor.

| Vista exterior | Corte (mecanismo) |
|---|---|
| ![Granja de sandías](img/melon_small_exterior.jpg) | ![Corte](img/melon_small_corte.jpg) |

### Cómo funciona

- Los tallos crecen sobre tierra de cultivo hidratada, con linternas marinas al lado para que tengan luz.
- Un **observador** encima de cada tallo detecta cuándo cambia a «unido», es decir, cuándo ha salido el fruto.
- El **pistón** de encima del fruto lo aplasta; la sandía se rompe y suelta las rodajas.
- El fruto crece sobre **barro** con tolvas debajo, y también hay tolvas bajo la tierra de cultivo, por si una rodaja rueda hasta el tallo.

> **Consejo:** El pistón nunca toca el tallo, así que la granja no se atasca ni forma relojes.

### Tamaños

| Tamaño | Medidas (ancho × alto × fondo) | Producción estimada |
|---|---|---|
| pequeña | 8 × 6 × 5 | ~60 sandías/h (6 tallos) |
| mediana | 14 × 6 × 5 | ~120 sandías/h (12 tallos) |
| grande | 26 × 6 × 5 | ~240 sandías/h (24 tallos) |

### Materiales (pequeña)

| Material | Cantidad |
|---|---|
| Ladrillos de piedra | 106 |
| Tolva | 12 |
| Cofre | 1 |
| Tierra | 6 |
| Barro | 6 |
| Cristal | 11 |
| Linterna marina | 6 |
| Semillas de sandía | 6 |
| Observador | 6 |
| Pistón | 6 |
| Polvo de redstone | 6 |
| Cubo con agua | 1 |

[↑ Índice](#índice)

## Granja de calabazas

**Produce:** Calabazas.  
**Dónde:** En cualquier lugar del mundo normal.  
**Cómo:** elígela en el **Libro de granjas** y asígnala a un constructor.

| Vista exterior | Corte (mecanismo) |
|---|---|
| ![Granja de calabazas](img/pumpkin_small_exterior.jpg) | ![Corte](img/pumpkin_small_corte.jpg) |

### Cómo funciona

- Es el mismo diseño que la granja de sandías, con tallos de calabaza: el observador vigila el tallo, el pistón aplasta la calabaza y las tolvas la llevan al cofre.

> **Consejo:** Puedes construirla en cualquier orientación: el plano se gira hacia donde miras.

### Tamaños

| Tamaño | Medidas (ancho × alto × fondo) | Producción estimada |
|---|---|---|
| pequeña | 8 × 6 × 5 | ~60 calabazas/h (6 tallos) |
| mediana | 14 × 6 × 5 | ~120 calabazas/h (12 tallos) |
| grande | 26 × 6 × 5 | ~240 calabazas/h (24 tallos) |

### Materiales (pequeña)

| Material | Cantidad |
|---|---|
| Ladrillos de piedra | 106 |
| Tolva | 12 |
| Cofre | 1 |
| Tierra | 6 |
| Barro | 6 |
| Cristal | 11 |
| Linterna marina | 6 |
| Semillas de calabaza | 6 |
| Observador | 6 |
| Pistón | 6 |
| Polvo de redstone | 6 |
| Cubo con agua | 1 |

[↑ Índice](#índice)

## Granja de kelp

**Produce:** Kelp (para bloques de kelp seco como combustible).  
**Dónde:** En cualquier lugar del mundo normal (lleva su propia agua).  
**Cómo:** elígela en el **Libro de granjas** y asígnala a un constructor.

| Vista exterior | Corte (mecanismo) |
|---|---|
| ![Granja de kelp](img/kelp_small_exterior.jpg) | ![Corte](img/kelp_small_corte.jpg) |

### Cómo funciona

- Cada planta de kelp tiene un **observador** que mira su BASE: cuando el kelp crece, la base pasa de «cabeza» a «tallo» y el observador lo nota.
- El **pistón** corta lo que ha crecido encima de la base. Al cortar, la base vuelve a ser cabeza con una edad al azar, así que nunca se atasca en la edad máxima.
- El pistón empuja lo cortado a una fila de agua tapada por arriba, con **tolvas** debajo que lo recogen.
- El hueco que deja la cabeza del pistón se vuelve a llenar de agua solo, porque tiene dos fuentes al lado.

> **Consejo:** Funciona en cualquier sitio: la granja lleva su propia agua.

### Tamaños

| Tamaño | Medidas (ancho × alto × fondo) | Producción estimada |
|---|---|---|
| pequeña | 17 × 5 × 6 | ~60 kelp/h (8 plantas) |
| mediana | 33 × 5 × 6 | ~120 kelp/h (16 plantas) |
| grande | 65 × 5 × 6 | ~240 kelp/h (32 plantas) |

### Materiales (pequeña)

| Material | Cantidad |
|---|---|
| Ladrillos de piedra | 424 |
| Tolva | 15 |
| Cofre | 1 |
| Alga | 8 |
| Observador | 8 |
| Cristal | 1 |
| Pistón | 8 |
| Polvo de redstone | 8 |
| Cubo con agua | 1 |

[↑ Índice](#índice)

## Granja de bambú

**Produce:** Bambú (combustible y andamios).  
**Dónde:** Al aire libre: el bambú necesita luz.  
**Cómo:** elígela en el **Libro de granjas** y asígnala a un constructor.

| Vista exterior | Corte (mecanismo) |
|---|---|
| ![Granja de bambú](img/bamboo_medium_exterior.jpg) | ![Corte](img/bamboo_medium_corte.jpg) |

### Cómo funciona

- El bambú crece sobre **barro**.
- El observador de arriba lo ve cuando llega a 10 bloques de alto. Una torre de observadores mirando hacia arriba se pasa el pulso de uno a otro hasta el **pistón** de abajo.
- El pistón rompe el 2.º bloque y cae todo lo de encima. Las tolvas que hay bajo el barro lo recogen.
- A 10 de alto siempre llega: el bambú solo puede dejar de crecer a partir de 11.

> **Consejo:** Constrúyela al aire libre: el bambú necesita luz.

### Tamaños

| Tamaño | Medidas (ancho × alto × fondo) | Producción estimada |
|---|---|---|
| mediana | 14 × 13 × 5 | ~200 bambú/h (12 columnas) |
| grande | 26 × 13 × 5 | ~400 bambú/h (24 columnas) |

### Materiales (mediana)

| Material | Cantidad |
|---|---|
| Ladrillos de piedra | 122 |
| Tolva | 24 |
| Cofre | 1 |
| Barro | 24 |
| Cristal | 199 |
| Bambú | 12 |
| Pistón | 12 |
| Observador | 96 |

[↑ Índice](#índice)

## Asador de pollo

**Produce:** Pollo asado y plumas, sin hacer nada.  
**Dónde:** En cualquier lugar. Trae las gallinas (en creativo se generan).  
**Cómo:** elígela en el **Libro de granjas** y asígnala a un constructor.

| Vista exterior | Corte (mecanismo) |
|---|---|
| ![Asador de pollo](img/chicken_small_exterior.jpg) | ![Corte](img/chicken_small_corte.jpg) |

### Cómo funciona

- Las gallinas viven sobre **tolvas**: cada huevo cae a una tolva y va al **dispensador**.
- Dos **observadores** que se miran forman un reloj que dispara el dispensador sin parar, y este lanza los huevos al criadero.
- El criadero tiene **losas** con **lava** encima. Los pollitos (0,35 de alto) caben en el hueco de medio bloque; al crecer (0,7) tocan la lava y mueren asados. El pollo asado y las plumas caen a las tolvas de debajo de las losas.

> **Consejo:** En supervivencia, trae las gallinas a menos de 8 bloques del constructor y él las mete en el corral.

### Tamaños

| Tamaño | Medidas (ancho × alto × fondo) | Producción estimada |
|---|---|---|
| pequeña | 10 × 5 × 5 | ~9 pollos asados + plumas/h (8 gallinas) |
| mediana | 14 × 5 × 5 | ~18 pollos asados + plumas/h (16 gallinas) |
| grande | 22 × 5 × 5 | ~36 pollos asados + plumas/h (32 gallinas) |

### Materiales (pequeña)

| Material | Cantidad |
|---|---|
| Ladrillos de piedra | 108 |
| Tolva | 11 |
| Cofre | 1 |
| Dispensador | 1 |
| Losa de ladrillos de piedra | 3 |
| Cristal | 51 |
| Observador | 2 |
| Cubo con lava | 3 |

**Mobs:** 8 × Pollo (tráelos a menos de 8 bloques del constructor; en creativo aparecen solos).

[↑ Índice](#índice)

## Granja de zanahorias (aldeano granjero)

**Produce:** Zanahorias (también hay versión de patatas) recogidas por un aldeano granjero.  
**Dónde:** Mundo normal. Trae un aldeano sin profesión o granjero; el campo está iluminado de noche.  
**Cómo:** elígela en el **Libro de granjas** y asígnala a un constructor.

| Vista exterior | Corte (mecanismo) |
|---|---|
| ![Granja de zanahorias (aldeano granjero)](img/villager_carrots_small_exterior.jpg) | ![Corte](img/villager_carrots_small_corte.jpg) |

### Cómo funciona

- Un aldeano **granjero** trabaja un campo de 5×5 alrededor de su compostador: cosecha lo maduro y vuelve a plantar.
- El campo está sobre **tolvas**, que recogen a través de la tierra de cultivo (15/16 de alto).
- Truco: el granjero recoge todo lo que tiene cerca si le cabe en el inventario. Por eso llega con 7 de sus 8 huecos ocupados por 1 pan cada uno y el octavo lleno de semillas. Así solo recoge lo justo para replantar, y el resto cae a las tolvas.
- Hay faroles en las esquinas para que no aparezcan monstruos dentro por la noche.

> **Consejo:** Trae un aldeano sin profesión o ya granjero (un aldeano tonto no sirve). En supervivencia cuesta 7 panes y 64 semillas.

### Tamaños

| Tamaño | Medidas (ancho × alto × fondo) | Producción estimada |
|---|---|---|
| pequeña | 7 × 4 × 7 | ~50 zanahorias/h (1 campo, 23 plantas) |
| mediana | 16 × 4 × 7 | ~100 zanahorias/h (2 campos) |
| grande | 34 × 4 × 7 | ~200 zanahorias/h (4 campos) |

### Materiales (pequeña)

| Material | Cantidad |
|---|---|
| Ladrillos de piedra | 46 |
| Tolva | 25 |
| Cofre | 1 |
| Cristal | 1 |
| Losa de ladrillos de piedra | 1 |
| Tierra | 23 |
| Compostador | 1 |
| Zanahoria | 87 |
| Valla de roble | 24 |
| Farol | 4 |
| Pan | 7 |

**Mobs:** 1 × aldeano (sin profesión o granjero) (tráelos a menos de 8 bloques del constructor; en creativo aparecen solos).

[↑ Índice](#índice)

## Granja de patatas (aldeano granjero)

**Produce:** Patatas recogidas por un aldeano granjero.  
**Dónde:** Mundo normal. Trae un aldeano sin profesión o granjero; el campo está iluminado de noche.  
**Cómo:** elígela en el **Libro de granjas** y asígnala a un constructor.

*(Mismo aspecto que la granja de zanahorias.)*

### Cómo funciona

- Es el mismo diseño que la granja de zanahorias, con patatas: mira la explicación de esa granja.

> **Consejo:** Trae un aldeano sin profesión o ya granjero (un aldeano tonto no sirve). En supervivencia cuesta 7 panes y 64 patatas.

### Tamaños

| Tamaño | Medidas (ancho × alto × fondo) | Producción estimada |
|---|---|---|
| pequeña | 7 × 4 × 7 | ~50 patatas/h (1 campo, 23 plantas) |
| mediana | 16 × 4 × 7 | ~100 patatas/h (2 campos) |
| grande | 34 × 4 × 7 | ~200 patatas/h (4 campos) |

### Materiales (pequeña)

| Material | Cantidad |
|---|---|
| Ladrillos de piedra | 46 |
| Tolva | 25 |
| Cofre | 1 |
| Cristal | 1 |
| Losa de ladrillos de piedra | 1 |
| Tierra | 23 |
| Compostador | 1 |
| Patata | 87 |
| Valla de roble | 24 |
| Farol | 4 |
| Pan | 7 |

**Mobs:** 1 × aldeano (sin profesión o granjero) (tráelos a menos de 8 bloques del constructor; en creativo aparecen solos).

[↑ Índice](#índice)

## Granja de trigo (aldeano granjero)

**Produce:** Trigo, y además polvo de hueso.  
**Dónde:** Mundo normal. Trae un aldeano sin profesión o granjero. Las semillas que sobran salen como polvo de hueso.  
**Cómo:** elígela en el **Libro de granjas** y asígnala a un constructor.

| Vista exterior | Corte (mecanismo) |
|---|---|
| ![Granja de trigo (aldeano granjero)](img/villager_wheat_small_exterior.jpg) | ![Corte](img/villager_wheat_small_corte.jpg) |

### Cómo funciona

- Es el mismo campo que el de zanahorias, con trigo.
- El granjero echa al compostador las semillas que le sobran (siempre se guarda 10) y el polvo de hueso sale por la tolva de debajo.

> **Consejo:** Con el trigo puedes criar vacas y ovejas, o hacer pan.

### Tamaños

| Tamaño | Medidas (ancho × alto × fondo) | Producción estimada |
|---|---|---|
| pequeña | 7 × 4 × 7 | ~29 trigos/h + polvo de hueso (1 campo) |
| mediana | 16 × 4 × 7 | ~58 trigos/h (2 campos) |
| grande | 34 × 4 × 7 | ~115 trigos/h (4 campos) |

### Materiales (pequeña)

| Material | Cantidad |
|---|---|
| Ladrillos de piedra | 46 |
| Tolva | 25 |
| Cofre | 1 |
| Cristal | 1 |
| Losa de ladrillos de piedra | 1 |
| Tierra | 23 |
| Compostador | 1 |
| Semillas de trigo | 87 |
| Valla de roble | 24 |
| Farol | 4 |
| Pan | 7 |

**Mobs:** 1 × aldeano (sin profesión o granjero) (tráelos a menos de 8 bloques del constructor; en creativo aparecen solos).

[↑ Índice](#índice)

## Criadero de aldeanos

**Produce:** Aldeanos nuevos sin parar.  
**Dónde:** Mundo normal. Trae 3 aldeanos (uno será el granjero). Los bebés caen al foso que lo rodea.  
**Cómo:** elígela en el **Libro de granjas** y asígnala a un constructor.

| Vista exterior | Corte (mecanismo) |
|---|---|
| ![Criadero de aldeanos](img/villager_breeder_medium_exterior.jpg) | ![Corte](img/villager_breeder_medium_corte.jpg) |

### Cómo funciona

- El recinto tiene un campo de zanahorias con un **granjero** y otros 2 aldeanos, y **6 camas** (3 para los adultos y 3 libres para los bebés).
- Cuando al granjero le sobra comida, se la da a los otros dos, que crían si hay una cama libre.
- Todo el borde del recinto está abierto con **1,5 bloques de alto**. Un bebé (0,975) que pise el borde cae al **foso** que rodea el recinto; un adulto (1,95) no cabe.
- El foso está 2 bloques más abajo: el bebé no puede volver. Esa noche, al no poder llegar a su cama durante un minuto, la suelta, y el criadero sigue.

> **Consejo:** Recoge a los aldeanos del foso cuando quieras, por ejemplo para la granja de hierro.

### Tamaños

| Tamaño | Medidas (ancho × alto × fondo) | Producción estimada |
|---|---|---|
| mediana | 15 × 6 × 14 | orientativo ~2 aldeanos/h (lo limita la comida) |

### Materiales (mediana)

| Material | Cantidad |
|---|---|
| Ladrillos de piedra | 269 |
| Valla de roble | 54 |
| Farol | 8 |
| Losa de ladrillos de piedra | 31 |
| Tierra | 23 |
| Compostador | 1 |
| Zanahoria | 23 |
| Cama roja | 6 |

**Mobs:** 1 × aldeano (sin profesión o granjero), 2 × Aldeano (tráelos a menos de 8 bloques del constructor; en creativo aparecen solos).

[↑ Índice](#índice)

## Granja de hierro

**Produce:** Lingotes de hierro (y amapolas).  
**Dónde:** Mundo normal, a más de 100 bloques de aldeas. Los aldeanos tienen que poder dormir de noche.  
**Cómo:** elígela en el **Libro de granjas** y asígnala a un constructor.

| Vista exterior | Corte (mecanismo) |
|---|---|
| ![Granja de hierro](img/iron_small_exterior.jpg) | ![Corte](img/iron_small_corte.jpg) |

### Cómo funciona

- Tres **aldeanos** sobre sus camas y un **zombi** entre vallas. La valla mide 1,5: los mobs no pueden saltarla, pero la línea de visión pasa por encima (el cristal, en cambio, la tapa).
- Un aldeano asustado pide un gólem solo si ha **dormido** en el último día. Con el zombi a la vista no se acuestan nunca, así que una **persiana nocturna** (detector de luz invertido y pistón pegajoso) tapa la vista de noche.
- El gólem aparece en la gran **plataforma**: alrededor todo es cristal, donde no pueden aparecer. El agua lo lleva al pozo central, cae (los gólems no reciben daño por caída) y muere en la **lava**, que se sostiene sobre carteles.
- La cámara de la lava está a más de 16 bloques de los aldeanos, así que no les impide pedir el siguiente gólem.

> **Consejo:** Constrúyela a más de 100 bloques de una aldea. Los tamaños mediano y grande repiten el módulo con 32 bloques de separación para que los módulos no se estorben.

### Tamaños

| Tamaño | Medidas (ancho × alto × fondo) | Producción estimada |
|---|---|---|
| pequeña | 20 × 27 × 20 | ~200-250 lingotes/h (1 módulo, 3 aldeanos; solo de día) |
| mediana | 52 × 27 × 20 | ~400-500 lingotes/h (2 módulos) |
| grande | 52 × 27 × 52 | ~800-1.000 lingotes/h (4 módulos) |

### Materiales (pequeña)

| Material | Cantidad |
|---|---|
| Ladrillos de piedra | 515 |
| Tolva | 4 |
| Cofre | 1 |
| Cristal | 209 |
| Cartel de roble | 4 |
| Cubo con lava | 4 |
| Valla de roble | 35 |
| Cama roja | 3 |
| Pistón pegajoso | 1 |
| Sensor de luz solar | 1 |
| Cubo con agua | 1 |

**Mobs:** 3 × Aldeano, 1 × Zombi (tráelos a menos de 8 bloques del constructor; en creativo aparecen solos).

[↑ Índice](#índice)

## Torre de monstruos

**Produce:** Huesos, flechas, pólvora, carne podrida… de los monstruos del mundo normal.  
**Dónde:** Mundo normal. Quédate a 24-128 bloques; rinde más sobre el océano o con las cuevas iluminadas.  
**Cómo:** elígela en el **Libro de granjas** y asígnala a un constructor.

| Vista exterior | Corte (mecanismo) |
|---|---|
| ![Torre de monstruos](img/mob_tower_small_exterior.jpg) | ![Corte](img/mob_tower_small_corte.jpg) |

### Cómo funciona

- Capas oscuras con franjas de suelo de 1 de ancho y huecos de 2 con **trampillas abiertas**. Los mobs creen que las trampillas son suelo y caen (es el «truco de la trampilla»). Las arañas ni siquiera caben al aparecer.
- Caen a un piso de **agua** que los arrastra al pozo central. Las esquinas están rellenas para que el agua no forme remansos.
- Caen 30 bloques: la caída mata a todos, brujas incluidas. El botín cae a las tolvas y de ahí al cofre.

> **Consejo:** Quédate a una distancia de entre 24 y 128 bloques. Rinde mucho más sobre el océano o con las cuevas de alrededor iluminadas.

### Tamaños

| Tamaño | Medidas (ancho × alto × fondo) | Producción estimada |
|---|---|---|
| pequeña | 20 × 38 × 20 | orientativo ~300-600 objetos/h (1 capa) |
| mediana | 20 × 44 × 20 | orientativo ~600-1.200 objetos/h (2 capas) |
| grande | 20 × 56 × 20 | orientativo ~1.200-2.400 objetos/h (4 capas) |

### Materiales (pequeña)

| Material | Cantidad |
|---|---|
| Ladrillos de piedra | 1672 |
| Tolva | 4 |
| Cofre | 1 |
| Cristal | 1 |
| Trampilla de roble | 214 |
| Losa de ladrillos de piedra | 400 |
| Cubo con agua | 1 |

[↑ Índice](#índice)

## Granja de oro (piglins zombis)

**Produce:** Pepitas de oro y carne podrida de los piglins zombis.  
**Dónde:** Desiertos del Nether. Rinde mucho más en el techo del Nether (encima de la piedra base).  
**Cómo:** elígela en el **Libro de granjas** y asígnala a un constructor.

| Vista exterior | Corte (mecanismo) |
|---|---|
| ![Granja de oro (piglins zombis)](img/gold_small_exterior.jpg) | ![Corte](img/gold_small_corte.jpg) |

### Cómo funciona

- La plataforma es de **bloques de magma**: ahí solo pueden aparecer mobs inmunes al fuego.
- En el centro hay un **huevo de tortuga** en lo alto de un poste. Los piglins zombis van a por él desde 24 bloques, pero desde el anillo no lo alcanzan.
- Alrededor hay un anillo de 2 de ancho con **trampillas abiertas**: los piglins zombis caen y mueren tras 28 bloques de caída.

> **Consejo:** En los desiertos del Nether funciona, pero en el techo del Nether (encima de la piedra base) rinde muchísimo más.

### Tamaños

| Tamaño | Medidas (ancho × alto × fondo) | Producción estimada |
|---|---|---|
| pequeña | 19 × 32 × 19 | orientativo ~1.000 objetos/h en el techo (17×17) |
| mediana | 35 × 32 × 35 | orientativo ~3.500 objetos/h en el techo (33×33) |
| grande | 49 × 32 × 49 | orientativo ~7.000 objetos/h en el techo (47×47) |

### Materiales (pequeña)

| Material | Cantidad |
|---|---|
| Ladrillos de piedra | 670 |
| Tolva | 25 |
| Cofre | 1 |
| Cristal | 1 |
| Bloque de magma | 264 |
| Trampilla de roble | 24 |
| Valla de ladrillos del Nether | 75 |
| Huevo de tortuga | 1 |

[↑ Índice](#índice)

## Granja de endermans

**Produce:** Perlas de ender.  
**Dónde:** El End, en las islas exteriores, lejos de otra piedra del End.  
**Cómo:** elígela en el **Libro de granjas** y asígnala a un constructor.

| Vista exterior | Corte (mecanismo) |
|---|---|
| ![Granja de endermans](img/enderman_small_exterior.jpg) | ![Corte](img/enderman_small_corte.jpg) |

### Cómo funciona

- Un **endermite** en una vagoneta, sobre una columna: los endermans lo odian y van a por él.
- Está más alto que un enderman (2,9 de alto), así que lo ven pero no lo alcanzan.
- Caen por el anillo de **trampillas** abiertas, 46 bloques. Tienen 40 de vida, y si sobreviven a una caída se teletransportan.

> **Consejo:** Constrúyela en el End, en las islas exteriores, lejos de otra piedra del End. El endermite no desaparece (queda marcado como persistente).

### Tamaños

| Tamaño | Medidas (ancho × alto × fondo) | Producción estimada |
|---|---|---|
| pequeña | 19 × 52 × 19 | orientativo ~500 perlas/h (17×17) |
| mediana | 35 × 52 × 35 | orientativo ~1.800 perlas/h (33×33) |
| grande | 51 × 52 × 51 | orientativo ~4.000 perlas/h (49×49) |

### Materiales (pequeña)

| Material | Cantidad |
|---|---|
| Ladrillos de piedra | 1371 |
| Tolva | 25 |
| Cofre | 1 |
| Cristal | 1 |
| Trampilla de roble | 24 |
| Valla de roble | 72 |
| Raíl | 1 |
| Vagoneta | 1 |

**Mobs:** 1 × Endermite (tráelos a menos de 8 bloques del constructor; en creativo aparecen solos).

[↑ Índice](#índice)

---

Las producciones de cultivos se calculan con la mecánica de ticks aleatorios (randomTickSpeed 3). Las de aparición natural de mobs son orientativas: dependen mucho del entorno.
