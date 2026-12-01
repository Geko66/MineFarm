"""Genera docs/GUIA.md a partir de los datos y capturas del escaparate.

Uso:
    gradlew :fabric:runShowcase          (construye las granjas y hace las capturas)
    python tools/gen_guide.py            (copia las capturas a docs/img y escribe docs/GUIA.md)
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RUN = ROOT / "fabric/build/showcase"
IMG = ROOT / "docs/img"
GUIDE = ROOT / "docs/GUIA.md"

# Tamaño fotografiado de cada granja (el mismo que en el escaparate).
SHOWN = {"bamboo": "medium", "villager_breeder": "medium"}

DIMENSION = {"overworld": "Mundo normal", "nether": "Nether", "end": "End"}

# Explicación de cada granja: (qué produce, cómo funciona, consejos).
EXPLAIN = {
    "sugar_cane": (
        "Caña de azúcar sin parar.",
        [
            "La caña crece sobre **barro**, con agua al lado.",
            "Un **observador** vigila la altura del 3.er bloque. Cuando la caña llega ahí, el **pistón** rompe el 2.º bloque; "
            "la base queda y vuelve a crecer.",
            "El observador vigila otra altura distinta a la del pistón, así que no se forma un reloj.",
            "Lo que cae al agua o sobre el barro lo recogen las **tolvas** de debajo: el barro solo mide 14/16 y las tolvas "
            "recogen a través de él. Todo acaba en el cofre.",
        ],
        "El canal de agua no se gasta: basta con tener un cubo de agua en el cofre del constructor.",
    ),
    "melon": (
        "Sandías.",
        [
            "Los tallos crecen sobre tierra de cultivo hidratada, con linternas marinas al lado para que tengan luz.",
            "Un **observador** encima de cada tallo detecta cuándo cambia a «unido», es decir, cuándo ha salido el fruto.",
            "El **pistón** de encima del fruto lo aplasta; la sandía se rompe y suelta las rodajas.",
            "El fruto crece sobre **barro** con tolvas debajo, y también hay tolvas bajo la tierra de cultivo, por si una "
            "rodaja rueda hasta el tallo.",
        ],
        "El pistón nunca toca el tallo, así que la granja no se atasca ni forma relojes.",
    ),
    "pumpkin": (
        "Calabazas.",
        [
            "Es el mismo diseño que la granja de sandías, con tallos de calabaza: el observador vigila el tallo, el pistón "
            "aplasta la calabaza y las tolvas la llevan al cofre.",
        ],
        "Puedes construirla en cualquier orientación: el plano se gira hacia donde miras.",
    ),
    "kelp": (
        "Kelp (para bloques de kelp seco como combustible).",
        [
            "Cada planta de kelp tiene un **observador** que mira su BASE: cuando el kelp crece, la base pasa de «cabeza» a "
            "«tallo» y el observador lo nota.",
            "El **pistón** corta lo que ha crecido encima de la base. Al cortar, la base vuelve a ser cabeza con una edad al "
            "azar, así que nunca se atasca en la edad máxima.",
            "El pistón empuja lo cortado a una fila de agua tapada por arriba, con **tolvas** debajo que lo recogen.",
            "El hueco que deja la cabeza del pistón se vuelve a llenar de agua solo, porque tiene dos fuentes al lado.",
        ],
        "Funciona en cualquier sitio: la granja lleva su propia agua.",
    ),
    "bamboo": (
        "Bambú (combustible y andamios).",
        [
            "El bambú crece sobre **barro**.",
            "El observador de arriba lo ve cuando llega a 10 bloques de alto. Una torre de observadores mirando hacia arriba "
            "se pasa el pulso de uno a otro hasta el **pistón** de abajo.",
            "El pistón rompe el 2.º bloque y cae todo lo de encima. Las tolvas que hay bajo el barro lo recogen.",
            "A 10 de alto siempre llega: el bambú solo puede dejar de crecer a partir de 11.",
        ],
        "Constrúyela al aire libre: el bambú necesita luz.",
    ),
    "chicken": (
        "Pollo asado y plumas, sin hacer nada.",
        [
            "Las gallinas viven sobre **tolvas**: cada huevo cae a una tolva y va al **dispensador**.",
            "Dos **observadores** que se miran forman un reloj que dispara el dispensador sin parar, y este lanza los huevos al criadero.",
            "El criadero tiene **losas** con **lava** encima. Los pollitos (0,35 de alto) caben en el hueco de medio bloque; "
            "al crecer (0,7) tocan la lava y mueren asados. El pollo asado y las plumas caen a las tolvas de debajo de las losas.",
        ],
        "En supervivencia, trae las gallinas a menos de 8 bloques del constructor y él las mete en el corral.",
    ),
    "villager_carrots": (
        "Zanahorias (también hay versión de patatas) recogidas por un aldeano granjero.",
        [
            "Un aldeano **granjero** trabaja un campo de 5×5 alrededor de su compostador: cosecha lo maduro y vuelve a plantar.",
            "El campo está sobre **tolvas**, que recogen a través de la tierra de cultivo (15/16 de alto).",
            "Truco: el granjero recoge todo lo que tiene cerca si le cabe en el inventario. Por eso llega con 7 de sus 8 huecos "
            "ocupados por 1 pan cada uno y el octavo lleno de semillas. Así solo recoge lo justo para replantar, y el resto cae "
            "a las tolvas.",
            "Hay faroles en las esquinas para que no aparezcan monstruos dentro por la noche.",
        ],
        "Trae un aldeano sin profesión o ya granjero (un aldeano tonto no sirve). En supervivencia cuesta 7 panes y 64 semillas.",
    ),
    "villager_wheat": (
        "Trigo, y además polvo de hueso.",
        [
            "Es el mismo campo que el de zanahorias, con trigo.",
            "El granjero echa al compostador las semillas que le sobran (siempre se guarda 10) y el polvo de hueso sale por la "
            "tolva de debajo.",
        ],
        "Con el trigo puedes criar vacas y ovejas, o hacer pan.",
    ),
    "villager_breeder": (
        "Aldeanos nuevos sin parar.",
        [
            "El recinto tiene un campo de zanahorias con un **granjero** y otros 2 aldeanos, y **6 camas** "
            "(3 para los adultos y 3 libres para los bebés).",
            "Cuando al granjero le sobra comida, se la da a los otros dos, que crían si hay una cama libre.",
            "Todo el borde del recinto está abierto con **1,5 bloques de alto**. Un bebé (0,975) que pise el borde cae al "
            "**foso** que rodea el recinto; un adulto (1,95) no cabe.",
            "El foso está 2 bloques más abajo: el bebé no puede volver. Esa noche, al no poder llegar a su cama durante un "
            "minuto, la suelta, y el criadero sigue.",
        ],
        "Recoge a los aldeanos del foso cuando quieras, por ejemplo para la granja de hierro.",
    ),
    "iron": (
        "Lingotes de hierro (y amapolas).",
        [
            "Tres **aldeanos** sobre sus camas y un **zombi** entre vallas. La valla mide 1,5: los mobs no pueden saltarla, pero "
            "la línea de visión pasa por encima (el cristal, en cambio, la tapa).",
            "Un aldeano asustado pide un gólem solo si ha **dormido** en el último día. Con el zombi a la vista no se acuestan "
            "nunca, así que una **persiana nocturna** (detector de luz invertido y pistón pegajoso) tapa la vista de noche.",
            "El gólem aparece en la gran **plataforma**: alrededor todo es cristal, donde no pueden aparecer. El agua lo lleva "
            "al pozo central, cae (los gólems no reciben daño por caída) y muere en la **lava**, que se sostiene sobre carteles.",
            "La cámara de la lava está a más de 16 bloques de los aldeanos, así que no les impide pedir el siguiente gólem.",
        ],
        "Constrúyela a más de 100 bloques de una aldea. Los tamaños mediano y grande repiten el módulo con 32 bloques de "
        "separación para que los módulos no se estorben.",
    ),
    "mob_tower": (
        "Huesos, flechas, pólvora, carne podrida… de los monstruos del mundo normal.",
        [
            "Capas oscuras con franjas de suelo de 1 de ancho y huecos de 2 con **trampillas abiertas**. Los mobs creen que "
            "las trampillas son suelo y caen (es el «truco de la trampilla»). Las arañas ni siquiera caben al aparecer.",
            "Caen a un piso de **agua** que los arrastra al pozo central. Las esquinas están rellenas para que el agua no forme remansos.",
            "Caen 30 bloques: la caída mata a todos, brujas incluidas. El botín cae a las tolvas y de ahí al cofre.",
        ],
        "Quédate a una distancia de entre 24 y 128 bloques. Rinde mucho más sobre el océano o con las cuevas de alrededor iluminadas.",
    ),
    "gold": (
        "Pepitas de oro y carne podrida de los piglins zombis.",
        [
            "La plataforma es de **bloques de magma**: ahí solo pueden aparecer mobs inmunes al fuego.",
            "En el centro hay un **huevo de tortuga** en lo alto de un poste. Los piglins zombis van a por él desde 24 bloques, "
            "pero desde el anillo no lo alcanzan.",
            "Alrededor hay un anillo de 2 de ancho con **trampillas abiertas**: los piglins zombis caen y mueren tras 28 bloques "
            "de caída.",
        ],
        "En los desiertos del Nether funciona, pero en el techo del Nether (encima de la piedra base) rinde muchísimo más.",
    ),
    "enderman": (
        "Perlas de ender.",
        [
            "Un **endermite** en una vagoneta, sobre una columna: los endermans lo odian y van a por él.",
            "Está más alto que un enderman (2,9 de alto), así que lo ven pero no lo alcanzan.",
            "Caen por el anillo de **trampillas** abiertas, 46 bloques. Tienen 40 de vida, y si sobreviven a una caída se "
            "teletransportan.",
        ],
        "Constrúyela en el End, en las islas exteriores, lejos de otra piedra del End. El endermite no desaparece "
        "(queda marcado como persistente).",
    ),
}

ORDER = ["sugar_cane", "melon", "pumpkin", "kelp", "bamboo", "chicken", "villager_carrots", "villager_potatoes",
         "villager_wheat", "villager_breeder", "iron", "mob_tower", "gold", "enderman"]


def main():
    data = json.loads((RUN / "farms.json").read_text(encoding="utf-8"))
    by_type = {}
    for f in data:
        by_type.setdefault(f["type"], []).append(f)

    IMG.mkdir(parents=True, exist_ok=True)
    shots = RUN / "screenshots"
    from PIL import Image  # pip install pillow: las capturas pasan de ~1,2 MB (PNG) a ~200 KB (JPG)
    for png in shots.glob("*.png"):
        Image.open(png).convert("RGB").save(IMG / (png.stem + ".jpg"), "JPEG", quality=88, optimize=True)

    out = ["# Guía de granjas", "",
           "Fotos tomadas en el juego (herramienta `gradlew :fabric:runShowcase`, que construye todas las granjas en un mundo plano). "
           "Cada granja tiene una **vista exterior** y un **corte** por la mitad que enseña el mecanismo.", "",
           "![Todas las granjas](img/00_todas.jpg)", "",
           "## Cómo se construye cualquier granja", "",
           "Hacen falta tres cosas, todas con recetas de supervivencia:", "",
           "| Objeto | Receta | Para qué |", "|---|---|---|",
           "| **Libro de granjas** | libro + redstone + lingote de hierro (sin forma) | Elegir granja y tamaño |",
           "| **Constructor de granjas** | hierro, pistón, redstone, mesa de trabajo y observador | Dónde se construye; trae al minion |",
           "| **Cofre de obra** | 4 tablas, 4 lingotes de hierro y un cofre | 54 huecos para los materiales |", "",
           "1. **Clic derecho al aire con el libro**: se abre el menú con todas las granjas. Para cada una muestra sus tamaños, "
           "su producción por hora, dónde construirla, la lista de materiales y los mobs que hay que traer. Elige una y pulsa **Elegir**.",
           "2. **Coloca el constructor** en el suelo y haz **clic derecho sobre él con el libro**: la granja queda asignada y "
           "crece hacia donde miras. Agachado + clic derecho muestra los materiales y dibuja el contorno con partículas.",
           "3. Aparece la **vista previa**: la granja entera en fantasma (bloques azulados translúcidos) y, encima del "
           "constructor, un letrero con el progreso y lo que falta.",
           "4. Pon el **cofre de obra** pegado al constructor y llénalo con los materiales. El **minion constructor** sale "
           "volando, lleva cada bloque en la mano hasta su sitio y lo coloca; el fantasma se va rellenando.",
           "5. Si la granja necesita mobs (aldeanos, zombi, gallinas, endermite), tráelos a menos de 8 bloques del "
           "constructor: el minion los coloca. Al terminar, el minion desaparece y el constructor te devuelve su bloque.", "",
           "En **creativo** la obra es instantánea, sin minion, y los mobs aparecen solos.", "",
           "| Menú del libro | Vista previa (sin materiales todavía) | Minion construyendo |", "|---|---|---|",
           "| ![Libro de granjas](img/libro_de_granjas.jpg) | ![Vista previa](img/vista_previa.jpg) | ![Minion](img/minion_construyendo.jpg) |", "",
           "## Índice", ""]
    for t in ORDER:
        if t in by_type:
            out.append(f"- [{by_type[t][0]['farm']}](#{anchor(by_type[t][0]['farm'])})")
    out.append("")

    for t in ORDER:
        if t not in by_type:
            continue
        sizes = by_type[t]
        first = sizes[0]
        produces, how, tip = EXPLAIN.get(t, EXPLAIN.get(t.replace("potatoes", "carrots"), ("", [], "")))
        if t == "villager_potatoes":
            produces, how, tip = ("Patatas recogidas por un aldeano granjero.",
                                  ["Es el mismo diseño que la granja de zanahorias, con patatas: mira la explicación de esa granja."],
                                  EXPLAIN["villager_carrots"][2].replace("64 semillas", "64 patatas"))
        out += [f"## {first['farm']}", "", f"**Produce:** {produces}  ", f"**Dónde:** {first['where']}  ",
                "**Cómo:** elígela en el **Libro de granjas** y asígnala a un constructor.", ""]
        shown = SHOWN.get(t, "small")
        name = f"{t}_{shown}"
        if (IMG / f"{name}_exterior.jpg").exists():
            out += [f"| Vista exterior | Corte (mecanismo) |", "|---|---|",
                    f"| ![{first['farm']}](img/{name}_exterior.jpg) | ![Corte](img/{name}_corte.jpg) |", ""]
        elif t == "villager_potatoes":
            out += ["*(Mismo aspecto que la granja de zanahorias.)*", ""]
        out += ["### Cómo funciona", ""] + [f"- {line}" for line in how] + [""]
        if tip:
            out += [f"> **Consejo:** {tip}", ""]
        out += ["### Tamaños", "", "| Tamaño | Medidas (ancho × alto × fondo) | Producción estimada |", "|---|---|---|"]
        for s in sizes:
            out.append(f"| {s['sizeName']} | {s['dims']} | {s['rate']} |")
        out.append("")
        smallest = sizes[0]
        out += [f"### Materiales ({smallest['sizeName']})", "", "| Material | Cantidad |", "|---|---|"]
        for m in smallest["materials"]:
            out.append(f"| {m['item']} | {m['count']} |")
        out.append("")
        if smallest["mobs"]:
            out += ["**Mobs:** " + ", ".join(f"{m['count']} × {m['mob']}" for m in smallest["mobs"]) +
                    " (tráelos a menos de 8 bloques del constructor; en creativo aparecen solos).", ""]
        out += ["[↑ Índice](#índice)", ""]

    out += ["---", "",
            "Las producciones de cultivos se calculan con la mecánica de ticks aleatorios (randomTickSpeed 3). Las de "
            "aparición natural de mobs son orientativas: dependen mucho del entorno.", ""]
    GUIDE.write_text("\n".join(out), encoding="utf-8")
    print("guía escrita en", GUIDE, "con", len(list(IMG.glob('*.jpg'))), "imágenes")


def anchor(title):
    """Ancla de GitHub para un título."""
    keep = []
    for ch in title.lower():
        if ch.isalnum() or ch in "-_ ":
            keep.append(ch)
    return "".join(keep).strip().replace(" ", "-")


if __name__ == "__main__":
    main()
