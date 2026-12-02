"""Genera los textos (en_us / es_es), modelos de ítem y recetas de los planos. Uso: python tools/gen_resources.py

Los ritmos son estimaciones: los de cultivos salen de la mecánica de ticks aleatorios (randomTickSpeed 3) y los de
granjas de mobs con aparición natural son orientativos (dependen del entorno y no se pueden medir en GameTest).
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent / "common/src/main/resources"
ASSETS = ROOT / "assets/farmbuilder"
RECIPES = ROOT / "data/farmbuilder/recipe"

# id: (nombre en, nombre es, ingrediente del plano, dónde en, dónde es)
TYPES = {
    "sugar_cane": ("Sugar Cane Farm", "Granja de caña de azúcar", "minecraft:sugar_cane",
                   "Anywhere in the Overworld.", "En cualquier lugar del mundo normal."),
    "melon": ("Melon Farm", "Granja de sandías", "minecraft:melon_slice",
              "Anywhere in the Overworld.", "En cualquier lugar del mundo normal."),
    "pumpkin": ("Pumpkin Farm", "Granja de calabazas", "minecraft:pumpkin",
                "Anywhere in the Overworld.", "En cualquier lugar del mundo normal."),
    "kelp": ("Kelp Farm", "Granja de kelp", "minecraft:kelp",
             "Anywhere in the Overworld (brings its own water).", "En cualquier lugar del mundo normal (lleva su propia agua)."),
    "bamboo": ("Bamboo Farm", "Granja de bambú", "minecraft:bamboo",
               "Outdoors: bamboo needs light.", "Al aire libre: el bambú necesita luz."),
    "chicken": ("Cooked Chicken Farm", "Asador de pollo", "minecraft:egg",
                "Anywhere. Bring the hens (spawned for free in creative).", "En cualquier lugar. Trae las gallinas (en creativo se generan)."),
    "villager_carrots": ("Carrot Farm (farmer villager)", "Granja de zanahorias (aldeano granjero)", "minecraft:carrot",
                         "Overworld. Bring an unemployed or farmer villager; the field is lit at night.",
                         "Mundo normal. Trae un aldeano sin profesión o granjero; el campo está iluminado de noche."),
    "villager_potatoes": ("Potato Farm (farmer villager)", "Granja de patatas (aldeano granjero)", "minecraft:potato",
                          "Overworld. Bring an unemployed or farmer villager; the field is lit at night.",
                          "Mundo normal. Trae un aldeano sin profesión o granjero; el campo está iluminado de noche."),
    "villager_wheat": ("Wheat Farm (farmer villager)", "Granja de trigo (aldeano granjero)", "minecraft:wheat",
                       "Overworld. Bring an unemployed or farmer villager. Excess seeds become bone meal.",
                       "Mundo normal. Trae un aldeano sin profesión o granjero. Las semillas que sobran salen como polvo de hueso."),
    "villager_breeder": ("Villager Breeder", "Criadero de aldeanos", "minecraft:bread",
                         "Overworld. Bring 3 villagers (one becomes the farmer). Babies drop into the surrounding moat.",
                         "Mundo normal. Trae 3 aldeanos (uno será el granjero). Los bebés caen al foso que lo rodea."),
    "iron": ("Iron Farm", "Granja de hierro", "minecraft:iron_ingot",
             "Overworld, 100+ blocks from villages. The villagers must be able to sleep at night.",
             "Mundo normal, a más de 100 bloques de aldeas. Los aldeanos tienen que poder dormir de noche."),
    "mob_tower": ("Mob Tower", "Torre de monstruos", "minecraft:rotten_flesh",
                  "Overworld. Stay 24-128 blocks away; best over the ocean or with caves lit up.",
                  "Mundo normal. Quédate a 24-128 bloques; rinde más sobre el océano o con las cuevas iluminadas."),
    "gold": ("Gold Farm (zombified piglins)", "Granja de oro (piglins zombis)", "minecraft:gold_nugget",
             "Nether wastes. Far better on the Nether roof (above the bedrock).",
             "Desiertos del Nether. Rinde mucho más en el techo del Nether (encima de la piedra base)."),
    "enderman": ("Enderman Farm", "Granja de endermans", "minecraft:ender_pearl",
                 "The End, on the outer islands, away from other end stone.",
                 "El End, en las islas exteriores, lejos de otra piedra del End."),
}

RATES = {
    "sugar_cane_small": ("~23 sugar cane/h (7 columns)", "~23 cañas/h (7 columnas)"),
    "sugar_cane_medium": ("~50 sugar cane/h (15 columns)", "~50 cañas/h (15 columnas)"),
    "sugar_cane_large": ("~100 sugar cane/h (31 columns)", "~100 cañas/h (31 columnas)"),
    "melon_small": ("~60 melons/h (6 stems)", "~60 sandías/h (6 tallos)"),
    "melon_medium": ("~120 melons/h (12 stems)", "~120 sandías/h (12 tallos)"),
    "melon_large": ("~240 melons/h (24 stems)", "~240 sandías/h (24 tallos)"),
    "pumpkin_small": ("~60 pumpkins/h (6 stems)", "~60 calabazas/h (6 tallos)"),
    "pumpkin_medium": ("~120 pumpkins/h (12 stems)", "~120 calabazas/h (12 tallos)"),
    "pumpkin_large": ("~240 pumpkins/h (24 stems)", "~240 calabazas/h (24 tallos)"),
    "kelp_small": ("~60 kelp/h (8 plants)", "~60 kelp/h (8 plantas)"),
    "kelp_medium": ("~120 kelp/h (16 plants)", "~120 kelp/h (16 plantas)"),
    "kelp_large": ("~240 kelp/h (32 plants)", "~240 kelp/h (32 plantas)"),
    "bamboo_medium": ("~200 bamboo/h (12 columns)", "~200 bambú/h (12 columnas)"),
    "bamboo_large": ("~400 bamboo/h (24 columns)", "~400 bambú/h (24 columnas)"),
    "chicken_small": ("~9 cooked chicken + feathers/h (8 hens)", "~9 pollos asados + plumas/h (8 gallinas)"),
    "chicken_medium": ("~18 cooked chicken + feathers/h (16 hens)", "~18 pollos asados + plumas/h (16 gallinas)"),
    "chicken_large": ("~36 cooked chicken + feathers/h (32 hens)", "~36 pollos asados + plumas/h (32 gallinas)"),
    "villager_carrots_small": ("~50 carrots/h (1 field, 23 crops)", "~50 zanahorias/h (1 campo, 23 plantas)"),
    "villager_carrots_medium": ("~100 carrots/h (2 fields)", "~100 zanahorias/h (2 campos)"),
    "villager_carrots_large": ("~200 carrots/h (4 fields)", "~200 zanahorias/h (4 campos)"),
    "villager_potatoes_small": ("~50 potatoes/h (1 field, 23 crops)", "~50 patatas/h (1 campo, 23 plantas)"),
    "villager_potatoes_medium": ("~100 potatoes/h (2 fields)", "~100 patatas/h (2 campos)"),
    "villager_potatoes_large": ("~200 potatoes/h (4 fields)", "~200 patatas/h (4 campos)"),
    "villager_wheat_small": ("~29 wheat/h + bone meal (1 field)", "~29 trigos/h + polvo de hueso (1 campo)"),
    "villager_wheat_medium": ("~58 wheat/h (2 fields)", "~58 trigos/h (2 campos)"),
    "villager_wheat_large": ("~115 wheat/h (4 fields)", "~115 trigos/h (4 campos)"),
    "villager_breeder_medium": ("indicative ~2 villagers/h (limited by food)", "orientativo ~2 aldeanos/h (lo limita la comida)"),
    "iron_small": ("~200-250 iron/h (1 module, 3 villagers; daytime only)", "~200-250 lingotes/h (1 módulo, 3 aldeanos; solo de día)"),
    "iron_medium": ("~400-500 iron/h (2 modules)", "~400-500 lingotes/h (2 módulos)"),
    "iron_large": ("~800-1,000 iron/h (4 modules)", "~800-1.000 lingotes/h (4 módulos)"),
    "mob_tower_small": ("indicative ~300-600 drops/h (1 layer)", "orientativo ~300-600 objetos/h (1 capa)"),
    "mob_tower_medium": ("indicative ~600-1,200 drops/h (2 layers)", "orientativo ~600-1.200 objetos/h (2 capas)"),
    "mob_tower_large": ("indicative ~1,200-2,400 drops/h (4 layers)", "orientativo ~1.200-2.400 objetos/h (4 capas)"),
    "gold_small": ("indicative ~1,000 items/h on the roof (17x17)", "orientativo ~1.000 objetos/h en el techo (17×17)"),
    "gold_medium": ("indicative ~3,500 items/h on the roof (33x33)", "orientativo ~3.500 objetos/h en el techo (33×33)"),
    "gold_large": ("indicative ~7,000 items/h on the roof (47x47)", "orientativo ~7.000 objetos/h en el techo (47×47)"),
    "enderman_small": ("indicative ~500 pearls/h (17x17)", "orientativo ~500 perlas/h (17×17)"),
    "enderman_medium": ("indicative ~1,800 pearls/h (33x33)", "orientativo ~1.800 perlas/h (33×33)"),
    "enderman_large": ("indicative ~4,000 pearls/h (49x49)", "orientativo ~4.000 perlas/h (49×49)"),
}

NEW = {
    "item.farmbuilder.farm_book": ("Farm Book", "Libro de granjas"),
    "block.farmbuilder.build_chest": ("Build Chest", "Cofre de obra"),
    "entity.farmbuilder.minion": ("Builder Minion", "Minion constructor"),
    "farmbuilder.book.title": ("Farm Book", "Libro de granjas"),
    "farmbuilder.book.choose": ("Choose", "Elegir"),
    "farmbuilder.book.rate": ("Output: %s", "Producción: %s"),
    "farmbuilder.book.dims": ("Size: %s × %s × %s blocks", "Medidas: %s × %s × %s bloques"),
    "farmbuilder.book.materials": ("Materials:", "Materiales:"),
    "farmbuilder.book.mobs": ("Mobs to bring: %s", "Mobs que hay que traer: %s"),
    "farmbuilder.book.workers": ("Builder minions: %s", "Minions constructores: %s"),
    "farmbuilder.book.custom": ("From a datapack (%s)", "De un datapack (%s)"),
    "farmbuilder.where.custom": ("Farm added by a datapack.", "Granja añadida por un datapack."),
    "farmbuilder.rate.unknown": ("not specified", "sin indicar"),
    "farmbuilder.book.hint": ("Choose a farm and a size, then right-click a Farm Builder with the book.",
                              "Elige granja y tamaño; luego, clic derecho con el libro sobre un constructor."),
    "farmbuilder.msg.selected": ("Farm chosen: %s", "Granja elegida: %s"),
    "farmbuilder.msg.choose_first": ("First choose a farm in the book (right-click the air).",
                                     "Primero elige una granja en el libro (clic derecho al aire)."),
    "farmbuilder.msg.already_building": ("This Farm Builder is already building.", "Este constructor ya está en obras."),
    "farmbuilder.msg.placed": ("%s planned. Put a Build Chest with the materials next to the Farm Builder: the minions will start.",
                               "Obra de %s preparada. Pon un cofre de obra con los materiales junto al constructor: los minions empezarán."),
    "farmbuilder.status.no_farm": ("Right-click with a Farm Book to choose what to build",
                                   "Clic derecho con un libro de granjas para elegir qué construir"),
    "farmbuilder.tooltip.selected": ("Farm: %s", "Granja: %s"),
    "farmbuilder.tooltip.none_selected": ("No farm chosen yet", "Aún no has elegido granja"),
    "farmbuilder.tooltip.book.open": ("Right-click the air: choose farm and size", "Clic derecho al aire: elegir granja y tamaño"),
    "farmbuilder.tooltip.book.assign": ("Right-click a Farm Builder: start building the way you face",
                                        "Clic derecho en un constructor: empezar la obra hacia donde miras"),
    "farmbuilder.tooltip.book.info": ("Sneak + right-click a Farm Builder: materials and outline",
                                      "Agachado + clic derecho en un constructor: materiales y contorno"),
}

OBSOLETE_PREFIXES = ("item.farmbuilder.blueprint_", "farmbuilder.tooltip.blueprint", "farmbuilder.msg.size", "farmbuilder.tooltip.size")

COMMON = {
    "farmbuilder.farm_sized": ("%s (%s)", "%s (%s)"),
    "farmbuilder.size.small": ("small", "pequeña"),
    "farmbuilder.size.medium": ("medium", "mediana"),
    "farmbuilder.size.large": ("large", "grande"),
    "farmbuilder.msg.rate": ("Estimated output: %s (randomTickSpeed 3; mob farms depend on the surroundings)",
                             "Producción estimada: %s (randomTickSpeed 3; las de mobs dependen del entorno)"),
    "farmbuilder.msg.mob": (" - %s x %s: bring them within %s blocks of the builder (spawned for free in creative)",
                            " - %s x %s: tráelos a menos de %s bloques del constructor (en creativo se generan solos)"),
    "farmbuilder.tooltip.rate": ("Output: %s", "Producción: %s"),
    "farmbuilder.mob.farmer": ("villager (unemployed or farmer)", "aldeano (sin profesión o granjero)"),
    "farmbuilder.status.bring": ("bring a %s within %s blocks of the builder", "trae un %s a menos de %s bloques del constructor"),
    "farmbuilder.msg.wrong_dimension.nether": ("Note: this farm only works in the Nether.", "Ojo: esta granja solo funciona en el Nether."),
    "farmbuilder.msg.wrong_dimension.end": ("Note: this farm only works in the End.", "Ojo: esta granja solo funciona en el End."),
    "farmbuilder.msg.wrong_dimension.overworld": ("Note: this farm is designed for the Overworld.",
                                                  "Ojo: esta granja está pensada para el mundo normal."),
}


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def main():
    for lang, idx in (("en_us", 0), ("es_es", 1)):
        path = ASSETS / f"lang/{lang}.json"
        old = json.loads(path.read_text(encoding="utf-8"))
        # Se conservan las claves base; los nombres de planos y granjas se regeneran desde TYPES.
        out = {k: v for k, v in old.items()
               if not k.startswith(("item.farmbuilder.blueprint_", "farmbuilder.farm.", "farmbuilder.where.", "farmbuilder.rate."))}
        out = {k: v for k, v in out.items() if not k.startswith(OBSOLETE_PREFIXES)}
        for t, (en, es, _key, where_en, where_es) in TYPES.items():
            name = (en, es)[idx]
            out[f"farmbuilder.farm.{t}"] = name
            out[f"farmbuilder.where.{t}"] = (where_en, where_es)[idx]
        for t, v in RATES.items():
            out[f"farmbuilder.rate.{t}"] = v[idx]
        for k, v in list(COMMON.items()) + list(NEW.items()):
            out[k] = v[idx]
        path.write_text(json.dumps(out, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    RECIPES.mkdir(parents=True, exist_ok=True)
    # Los planos de cada granja se sustituyeron por el libro de granjas (v0.4): se retiran sus recursos.
    for t in TYPES:
        for old in (ASSETS / f"models/item/blueprint_{t}.json", RECIPES / f"blueprint_{t}.json",
                    ASSETS / f"textures/item/blueprint_{t}.png"):
            if old.exists():
                old.unlink()
    write_json(RECIPES / "farm_book.json", {
        "type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": [{"item": "minecraft:book"}, {"item": "minecraft:redstone"}, {"item": "minecraft:iron_ingot"}],
        "result": {"id": "farmbuilder:farm_book", "count": 1}})
    write_json(RECIPES / "build_chest.json", {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["PIP", "ICI", "PIP"],
        "key": {"P": {"tag": "minecraft:planks"}, "I": {"item": "minecraft:iron_ingot"}, "C": {"item": "minecraft:chest"}},
        "result": {"id": "farmbuilder:build_chest", "count": 1}})
    write_json(ASSETS / "blockstates/build_chest.json", {"variants": {"": {"model": "farmbuilder:block/build_chest"}}})
    write_json(ASSETS / "models/block/build_chest.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
        "top": "farmbuilder:block/build_chest_top", "side": "farmbuilder:block/build_chest_side", "bottom": "minecraft:block/oak_planks"}})
    write_json(ASSETS / "models/item/build_chest.json", {"parent": "farmbuilder:block/build_chest"})
    write_json(ASSETS / "models/item/farm_book.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "farmbuilder:item/farm_book"}})
    write_json(ROOT / "data/farmbuilder/loot_table/blocks/build_chest.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": "farmbuilder:build_chest"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    write_json(ROOT / "data/minecraft/tags/block/mineable/axe.json", {"values": ["farmbuilder:build_chest"]})
    print("resources:", len(TYPES), "types,", len(RATES), "sizes")


if __name__ == "__main__":
    main()
