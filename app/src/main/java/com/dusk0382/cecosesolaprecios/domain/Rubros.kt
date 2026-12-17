package com.dusk0382.cecosesolaprecios.domain

/**
 * Rubros derivados del nombre: la API no trae taxonomía usable (departments es
 * logística, tags mezcla producto con banderas operativas y tags amplios).
 * Nombre manda, tag específico ayuda, y Otros queda visible.
 */
enum class Rubro(val etiqueta: String) {
    MASCOTAS("Mascotas"),
    FERRETERIA("Ferretería"),
    FRUTAS_Y_VERDURAS("Frutas y verduras"),
    BEBIDAS_Y_LACTEOS("Bebidas y lácteos"),
    DULCES_Y_SNACKS("Dulces y snacks"),
    PANADERIA("Panadería"),
    SALSAS_Y_ADEREZOS("Salsas y aderezos"),
    DESPENSA("Despensa"),
    LIMPIEZA_Y_ASEO("Limpieza y aseo"),
    OTROS("Otros"),
}

/** Límites de palabra y plural opcional (es/s) evitan falsos positivos como "descremada". */
private fun reg(vararg alternativas: String): Regex =
    Regex("\\b(?:" + alternativas.joinToString("|") + ")(?:es|s)?\\b")

/**
 * El orden es prioridad de match: limpieza/aseo antes de bebidas y despensa
 * ("crema dental", "pasta dental"), y bebidas antes de frutas (fruta como
 * ingrediente). Otros queda visible, no escondido.
 */
private val REGLAS: List<Pair<Rubro, Regex>> = listOf(
    // Estrecho: "Pan de Perros Caliente" no es mascota; "gato" también agarra café.
    Rubro.MASCOTAS to reg("perrarina", "mascota", "alimento para perro", "alimento para gato"),
    // Sin "tornillo" (forma de pasta) ni "cable" (genérico): solo eléctrico real.
    Rubro.FERRETERIA to reg("bombillo", "fosforo", "led"),
    Rubro.LIMPIEZA_Y_ASEO to reg(
        "detergente", "jabon", "limpiador", "limpieza", "desinfectante", "cloro", "lavaplatos",
        "lavalozas", "lava lava", "suavizante", "suavisante", "blanqueador", "esponja", "escoba",
        "trapero", "bolsa", "saco", "papel", "servilleta", "aluminio", "plastico", "desechable",
        "multiuso", "cera", "vela", "velon", "tobo", "toallin", "toalla", "shampoo", "shampu",
        "champu", "dental", "cepillo", "desodorante", "prestobarba", "panal", "higiene", "mentol",
        "avivir", "nutribela", "nutribella", "protector", "oki", "cabello",
        "crema de peinar", "acondicionador", "colgate", "skala", "coletos",
    ),
    Rubro.BEBIDAS_Y_LACTEOS to reg(
        "leche", "lacteo", "yogur", "queso", "mantequilla", "matequilla", "jugo", "malta", "refresco",
        "bebida", "agua", "cerveza", "vino", "nescafe", "cafe", "chocolate", "malteada", "suero",
        "natilla", "cerelac", "chicha", "manzanilla", "yogurt",
    ),
    Rubro.FRUTAS_Y_VERDURAS to reg(
        "verdura", "fruta", "tomate", "cebolla", "papa", "zanahoria", "lechuga", "repollo", "aji",
        "cilantro", "perejil", "platano", "cambur", "topocho", "naranja", "limon", "aguacate", "yuca",
        "auyama", "remolacha", "espinaca", "rabano", "pepino", "pimenton", "guayaba", "mango", "pina",
        "melon", "patilla", "matero", "abono", "brote", "tamarindo", "quinchoncho", "jamaica", "manzana",
        "ajo", "guisante", "uvas pasas",
    ),
    Rubro.DULCES_Y_SNACKS to reg(
        "dulce", "chucheria", "chupeta", "caramelo", "chicle", "golosina", "gelatina", "flip", "pudin",
        "merengada", "snack", "papita", "mani", "galleton", "galleta", "galeta", "helado", "sirope",
        "mermelada", "arequipe", "cocada", "pepito", "pepitona", "maizorito", "miel", "compota",
        "crema de arroz", "nestun",
    ),
    // `pan` solo al principio: "Harina Pan" al final no es panadería.
    Rubro.PANADERIA to Regex(
        "^(?:pan(?:es|s)?)\\b|" +
            "\\b(?:panad|baguette|arepa|tortilla|pastel|torta|semita|francela|" +
            "bizcocho|ponque|cachito|catalina|panetton)(?:es|s)?\\b",
    ),
    Rubro.SALSAS_Y_ADEREZOS to reg(
        "salsa", "mayonesa", "mostaza", "ketchup", "aderezo", "vinagre", "aceite", "manteca",
        "margarina", "alino", "adobo", "cubito", "condimento", "azafran", "oregano", "comino",
        "curcuma", "aceituna", "alcaparra", "sal",
    ),
    Rubro.DESPENSA to reg(
        "arroz", "pasta", "tallarin", "espagueti", "spaghetti", "macarron", "fideo", "harina", "maizina",
        "maiz", "cachapa", "avena", "granos", "caraota", "frijol", "garbanzo", "lenteja", "azucar", "panela",
        "levadura", "cereal", "fororo", "cornflake", "hojuela", "atun", "sardina", "enlatado",
        "encurtido", "girasol", "trigo", "granola", "sopa", "soya", "afrecho", "huevo", "mortadela",
        "diablito", "pizza", "pasticho", "vainilla", "nutrisoy", "frutos secos",
    ),
)

/** Solo tags específicos; amplios u operativos empeoran la clasificación. */
private val TAG_ARUBRO: Map<String, Rubro> = mapOf(
    "verdura" to Rubro.FRUTAS_Y_VERDURAS,
    "verduras" to Rubro.FRUTAS_Y_VERDURAS,
    "fruta" to Rubro.FRUTAS_Y_VERDURAS,
    "frutas" to Rubro.FRUTAS_Y_VERDURAS,
    "hortaliza" to Rubro.FRUTAS_Y_VERDURAS,
    "lacteos" to Rubro.BEBIDAS_Y_LACTEOS,
    "cafe" to Rubro.BEBIDAS_Y_LACTEOS,
    "bebida" to Rubro.BEBIDAS_Y_LACTEOS,
    "bebidas" to Rubro.BEBIDAS_Y_LACTEOS,
    "jugos" to Rubro.BEBIDAS_Y_LACTEOS,
    "panes" to Rubro.PANADERIA,
    "pan" to Rubro.PANADERIA,
    "panaderia" to Rubro.PANADERIA,
    "salsas" to Rubro.SALSAS_Y_ADEREZOS,
    "mayonesa" to Rubro.SALSAS_Y_ADEREZOS,
    "aderezo" to Rubro.SALSAS_Y_ADEREZOS,
    "aceite" to Rubro.SALSAS_Y_ADEREZOS,
    "cereales" to Rubro.DESPENSA,
    "cereal" to Rubro.DESPENSA,
    "pasta" to Rubro.DESPENSA,
    "granos" to Rubro.DESPENSA,
    "harina" to Rubro.DESPENSA,
    "enlatado" to Rubro.DESPENSA,
    "enlatados" to Rubro.DESPENSA,
    "sardina" to Rubro.DESPENSA,
    "caraotas" to Rubro.DESPENSA,
    "embutidos" to Rubro.DESPENSA,
    "chucheria" to Rubro.DULCES_Y_SNACKS,
    "chucherias" to Rubro.DULCES_Y_SNACKS,
    "confiteria" to Rubro.DULCES_Y_SNACKS,
    "galletas" to Rubro.DULCES_Y_SNACKS,
    "gelatina" to Rubro.DULCES_Y_SNACKS,
    "jabon" to Rubro.LIMPIEZA_Y_ASEO,
    "limpieza" to Rubro.LIMPIEZA_Y_ASEO,
    "detergente" to Rubro.LIMPIEZA_Y_ASEO,
)

/** El nombre manda; el tag específico resuelve el resto; sin match -> [Rubro.OTROS] visible. */
fun rubroDe(nombre: String, tags: List<String> = emptyList()): Rubro {
    val n = normalizarNombre(nombre)
    REGLAS.forEach { (rubro, patron) -> if (patron.containsMatchIn(n)) return rubro }
    tags.forEach { tag ->
        TAG_ARUBRO[normalizarNombre(tag)]?.let { return it }
    }
    return Rubro.OTROS
}

/** `Otros` es un cajón visible, no un error. */
fun Rubro.etiquetaVisible(): String = when (this) {
    Rubro.OTROS -> "Otros"
    else -> etiqueta
}

// Regex a nivel de archivo: formatearNombreProducto corre por tarjeta y recomposición.
private val RE_ESPACIOS = Regex("\\s+")

/** Nombre todo en mayúsculas pasa a sentence case; mixto no se toca (marcas/siglas). */
fun formatearNombreProducto(nombre: String): String {
    val limpio = nombre.replace(RE_ESPACIOS, " ").trim()
    val letras = limpio.filter { it.isLetter() }
    if (letras.isEmpty() || letras != letras.uppercase()) return limpio
    return limpio.lowercase().replaceFirstChar { it.titlecase() }
}
