# Granjas propias con datapacks

Desde la v0.5 puedes añadir granjas sin tocar el código: cada granja es un archivo JSON dentro de un datapack.
Aparecen en el menú del libro marcadas con ✦ y se construyen igual que las incluidas: vista previa, cofre de obra,
minions y materiales exactos.

## Dónde va el archivo

```
<mundo>/datapacks/mi_pack/
  pack.mcmeta                                 ("pack_format": 48 en 1.21.1)
  data/<espacio>/farmbuilder/farms/<nombre>.json
```

El id de la granja es `<espacio>:<nombre>` (por ejemplo `minefarm_ejemplo:cana_manual`), así que nunca choca con las
granjas incluidas. Tras copiar o cambiar el archivo, usa `/reload`: el servidor la vuelve a leer y la manda a todos
los jugadores. Los clientes no necesitan el datapack.

Hay un ejemplo completo en [`docs/datapack-ejemplo`](datapack-ejemplo): cópialo en la carpeta `datapacks` de tu mundo.

## Formato

```json
{
  "name": "Caña manual",
  "where": "Cualquier lugar del mundo normal. Se cosecha a mano.",
  "dimension": "overworld",
  "sizes": {
    "small": {
      "rate": "~20 cañas/h",
      "origin": [0, 0, 0],
      "palette": {
        "#": "minecraft:stone_bricks",
        "S": "minecraft:sand",
        "W": "minecraft:water",
        "G": "minecraft:glass",
        "C": "minecraft:sugar_cane"
      },
      "layers": [
        ["#####", "#####", "#####"],
        ["#####", "#SWS#", "#####"],
        ["GGGGG", "GC.CG", "GGGGG"]
      ],
      "entities": []
    }
  }
}
```

| Campo | Obligatorio | Qué es |
|---|---|---|
| `name` | sí | Nombre en el menú y en los mensajes (texto tal cual, sin traducción). |
| `where` | no | Dónde construirla, para el menú. |
| `dimension` | no | `overworld` (por defecto), `nether` o `end`. Si se construye en otra, el libro avisa. |
| `sizes` | sí | Uno o varios de `small`, `medium`, `large`. Los minions que trabajan: 1, 2 y 3. |
| `rate` | no | Producción por hora, para el menú. |
| `palette` | sí | Un carácter → un bloque, con propiedades si hace falta: `"minecraft:hopper[facing=east]"`. |
| `layers` | sí | Capas de abajo arriba. Cada capa es una lista de filas y cada fila una cadena de caracteres. |
| `origin` | no | Coordenada local del primer carácter de la primera capa (por defecto `[0, 0, 0]`). |
| `entities` | no | Mobs: `{"pos": [x, y, z], "kind": "villager"}`, en las mismas coordenadas que las capas. |

**Cómo se orienta.** Las plantillas se escriben como si miraras al norte desde el constructor:

- la **fila 0** es la que queda justo delante del constructor, y las siguientes se alejan;
- el **carácter 0** de cada fila está en la columna del constructor, y los siguientes quedan a su derecha;
- la **capa 0** está a la altura del constructor.

Con `origin` puedes desplazar todo (por ejemplo `[-1, 0, 0]` para que la granja empiece una columna a la izquierda).
Al construir mirando a otro lado, la granja entera gira, incluidas las tolvas, los pistones y los observadores.

**Aire.** `.` y el espacio son aire: el constructor despeja esa posición. Todo lo que hay en la caja de la granja se
despeja o se coloca; si hay cofres, hornos u otros bloques que no puede romper, el libro rechaza la obra.

**Mobs (`kind`).** `villager`, `zombie`, `chicken`, `endermite_cart` (endermite en una vagoneta), `farmer` y
`farmer_carrots`, `farmer_potatoes` o `farmer_wheat` (granjero con semillas y pan). En supervivencia los trae el jugador
a menos de 8 bloques del constructor; en creativo aparecen solos.

**Bloques que caen.** La arena, la grava y el polvo de hormigón caen si no tienen nada debajo: ponles una capa de base
(como en el ejemplo) en lugar de confiar en el suelo, que puede no estar donde crees.

**Materiales.** Se calculan solos a partir de los bloques: el agua no se gasta (basta un cubo), la lava sí, la tierra de
cultivo cuesta tierra y una cama cuesta un solo objeto.

## Límites y bloques no permitidos

- Como mucho **96 bloques por lado** y **120.000 bloques** por tamaño. Ninguna fila puede quedar detrás del constructor.
- Se rechazan los bloques que no se pueden romper (piedra base, bloques de comandos, barreras, bloques de estructura,
  portales...), los generadores de monstruos, los de las cámaras de desafío y la pizarra abismal reforzada.
- Entre todas las granjas de datapacks: hasta 256 granjas y unos 600.000 caracteres (lo que cabe en el paquete que se
  manda a los clientes).

Si un archivo tiene errores, el servidor lo ignora y lo explica en el registro (`latest.log`), por ejemplo:

```
[Farm Builder] granja de datapack descartada: mi_pack:torre: small: capa 2, fila 0: "X" no está en la paleta
```
