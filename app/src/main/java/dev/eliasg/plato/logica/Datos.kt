package dev.eliasg.plato.logica

// Generado desde la versión web. Calorías aproximadas para porciones típicas en Colombia.

enum class Lugar(val nombre: String, val corto: String) {
    TIENDA("Tienda o Oxxo", "Tienda"),
    RESTAURANTE("Corrientazo o restaurante", "Restaurante"),
    PANADERIA("Panadería", "Panadería"),
    RAPIDA("Comida rápida", "Rápida"),
    CAFETERIA("Cafetería de la U o del trabajo", "Cafetería"),
    CASA("En casa", "Casa"),
}

data class Opcion(val id: String, val nombre: String, val detalle: String, val kcal: Int, val prot: Int, val lugares: Set<Lugar>, val tipos: Set<TipoComida>)

val OPCIONES = listOf(
    Opcion("yogur-banano", "Yogur griego natural + un banano", "Griego sin azúcar, de 150 g. Llena más que el yogur dulce normal.", 230, 15, setOf(Lugar.TIENDA, Lugar.CAFETERIA, Lugar.CASA), setOf(TipoComida.DESAYUNO, TipoComida.SNACK)),
    Opcion("huevos-cocidos", "2 huevos cocidos + tinto sin azúcar", "Varias tiendas los tienen listos en la nevera.", 160, 13, setOf(Lugar.TIENDA, Lugar.CAFETERIA, Lugar.CASA), setOf(TipoComida.DESAYUNO, TipoComida.SNACK)),
    Opcion("sanduche-pollo", "Sánduche de pollo o pavo empacado", "Mejor en pan integral. Sin paquete de papas al lado.", 320, 20, setOf(Lugar.TIENDA, Lugar.CAFETERIA), setOf(TipoComida.DESAYUNO, TipoComida.ALMUERZO, TipoComida.CENA)),
    Opcion("atun-galletas", "Atún en agua + galletas de soda", "Una lata y 4 galletas. Si hay tomate o pepino, agrégalo.", 280, 27, setOf(Lugar.TIENDA, Lugar.CASA), setOf(TipoComida.ALMUERZO, TipoComida.CENA, TipoComida.SNACK)),
    Opcion("barra-proteina", "Barra de proteína", "Revisa la etiqueta: 15 g de proteína o más y menos de 220 kcal.", 200, 18, setOf(Lugar.TIENDA), setOf(TipoComida.SNACK)),
    Opcion("bebida-proteina", "Bebida láctea alta en proteína", "Las que dicen 15 g de proteína o más por botella.", 180, 20, setOf(Lugar.TIENDA), setOf(TipoComida.DESAYUNO, TipoComida.SNACK)),
    Opcion("mani", "Maní sin sal, paquete pequeño", "Uno solo, de 30 a 40 g. Es sano pero muy calórico.", 200, 9, setOf(Lugar.TIENDA, Lugar.CAFETERIA), setOf(TipoComida.SNACK)),
    Opcion("fruta", "Una fruta entera", "Manzana, banano, pera o mandarina.", 90, 1, setOf(Lugar.TIENDA, Lugar.CAFETERIA, Lugar.PANADERIA, Lugar.CASA, Lugar.RESTAURANTE, Lugar.RAPIDA), setOf(TipoComida.SNACK, TipoComida.DESAYUNO)),
    Opcion("queso-fruta", "Queso en tajadas o cuajada + una fruta", "Dos o tres tajadas, no el paquete completo.", 220, 12, setOf(Lugar.TIENDA, Lugar.CASA), setOf(TipoComida.SNACK, TipoComida.DESAYUNO)),
    Opcion("leche-banano", "Leche descremada (400 ml) + un banano", "Deslactosada si te cae mejor.", 250, 13, setOf(Lugar.TIENDA, Lugar.CASA), setOf(TipoComida.DESAYUNO, TipoComida.SNACK)),
    Opcion("wrap-nevera", "Wrap o ensalada de pollo de nevera", "La salsa aparte: usa la mitad.", 380, 25, setOf(Lugar.TIENDA, Lugar.CAFETERIA), setOf(TipoComida.ALMUERZO, TipoComida.CENA)),
    Opcion("avena-caja", "Avena en caja sin azúcar añadida", "La de 250 ml. Las \"tradicionales\" traen mucha azúcar.", 180, 7, setOf(Lugar.TIENDA), setOf(TipoComida.DESAYUNO, TipoComida.SNACK)),
    Opcion("corrientazo-armado", "Menú del día bien armado", "Proteína asada, ensalada doble, media porción de arroz y un cucharón de fríjol o lenteja. Pide \"sin papa ni plátano frito\".", 620, 42, setOf(Lugar.RESTAURANTE, Lugar.CAFETERIA), setOf(TipoComida.ALMUERZO)),
    Opcion("sopa-proteina", "Sopa de verduras + proteína asada + ensalada", "La sopa en vez del arroz. Buena para cenar en restaurante.", 520, 38, setOf(Lugar.RESTAURANTE), setOf(TipoComida.ALMUERZO, TipoComida.CENA)),
    Opcion("pescado-asado", "Pescado asado + ensalada + un patacón", "Asado o al vapor, no frito. Un patacón o media de arroz, no los dos.", 560, 40, setOf(Lugar.RESTAURANTE), setOf(TipoComida.ALMUERZO, TipoComida.CENA)),
    Opcion("pechuga-papa", "Pechuga a la plancha + ensalada + una papa cocida", "Casi todos los restaurantes la tienen aunque no esté en el menú.", 450, 42, setOf(Lugar.RESTAURANTE, Lugar.CAFETERIA), setOf(TipoComida.ALMUERZO, TipoComida.CENA)),
    Opcion("sopa-seco", "Sopa del día + seco con un solo carbohidrato", "Si el menú trae arroz, papa y plátano, quédate con uno y pide más ensalada.", 720, 36, setOf(Lugar.RESTAURANTE, Lugar.CAFETERIA), setOf(TipoComida.ALMUERZO)),
    Opcion("pericos-arepa", "Huevos pericos + una arepa pequeña + tinto", "Dos huevos. Tinto o café sin azúcar.", 380, 16, setOf(Lugar.PANADERIA, Lugar.CAFETERIA, Lugar.CASA, Lugar.RESTAURANTE), setOf(TipoComida.DESAYUNO, TipoComida.CENA)),
    Opcion("changua", "Changua + una tostada", "Caldo con leche y huevo: llena y es liviana.", 300, 16, setOf(Lugar.PANADERIA, Lugar.RESTAURANTE), setOf(TipoComida.DESAYUNO, TipoComida.CENA)),
    Opcion("almojabana-cafe", "Una almojábana + café con leche pequeño", "Sin azúcar. Solo una: es la mejor del mostrador porque trae queso.", 310, 11, setOf(Lugar.PANADERIA), setOf(TipoComida.DESAYUNO, TipoComida.SNACK)),
    Opcion("sanduche-panaderia", "Sánduche de jamón y queso sencillo", "Sin salsas. Con jugo en agua sin azúcar o agua.", 380, 18, setOf(Lugar.PANADERIA, Lugar.CAFETERIA), setOf(TipoComida.DESAYUNO, TipoComida.ALMUERZO, TipoComida.CENA)),
    Opcion("caldo-costilla", "Caldo de costilla pequeño + una arepa", "Desayuno fuerte para días largos.", 400, 22, setOf(Lugar.PANADERIA), setOf(TipoComida.DESAYUNO)),
    Opcion("salpicon", "Salpicón o fruta picada sin helado", "Sin crema, sin leche condensada.", 160, 2, setOf(Lugar.PANADERIA, Lugar.CAFETERIA), setOf(TipoComida.SNACK)),
    Opcion("yogur-fruta-pan", "Yogur con fruta picada", "Pide el yogur natural si lo tienen.", 220, 8, setOf(Lugar.PANADERIA, Lugar.CAFETERIA), setOf(TipoComida.SNACK, TipoComida.DESAYUNO)),
    Opcion("pollo-asado", "1/4 de pollo asado sin piel + ensalada + papa cocida", "Quitarle la piel ahorra unas 150 kcal. Cambia las papas fritas por la cocida o una arepa.", 480, 42, setOf(Lugar.RAPIDA), setOf(TipoComida.ALMUERZO, TipoComida.CENA)),
    Opcion("sub-pollo", "Sánduche de 15 cm de pollo en pan integral", "Todas las verduras. Mostaza o sin salsa.", 380, 25, setOf(Lugar.RAPIDA), setOf(TipoComida.ALMUERZO, TipoComida.CENA)),
    Opcion("hamburguesa-sencilla", "Hamburguesa sencilla sin papas", "Una sola carne. Con agua o gaseosa cero.", 520, 28, setOf(Lugar.RAPIDA), setOf(TipoComida.ALMUERZO, TipoComida.CENA)),
    Opcion("bowl", "Bowl o burrito sin tortilla", "Pollo, fríjol, media porción de arroz, verduras y pico de gallo. Sin queso fundido ni crema.", 560, 38, setOf(Lugar.RAPIDA), setOf(TipoComida.ALMUERZO, TipoComida.CENA)),
    Opcion("pizza-dos", "2 porciones de pizza de masa delgada + ensalada", "Pollo o jamón. Máximo dos, sin borde relleno.", 550, 25, setOf(Lugar.RAPIDA), setOf(TipoComida.ALMUERZO, TipoComida.CENA)),
    Opcion("pincho", "Pincho de pollo + una arepa pequeña", "Sin salsa rosada encima.", 420, 35, setOf(Lugar.RAPIDA), setOf(TipoComida.ALMUERZO, TipoComida.CENA)),
    Opcion("wrap-plancha", "Wrap de pollo a la plancha", "Pide el pollo a la plancha, no apanado.", 450, 30, setOf(Lugar.RAPIDA, Lugar.CAFETERIA), setOf(TipoComida.ALMUERZO, TipoComida.CENA)),
    Opcion("desayuno-rapida", "Sánduche de desayuno con huevo, sin papa", "El sencillo, sin tocineta extra ni papa hash. Café sin azúcar.", 350, 17, setOf(Lugar.RAPIDA), setOf(TipoComida.DESAYUNO)),
    Opcion("arepa-huevo", "Arepa con queso y huevo + tinto", "Una arepa, sin mantequilla encima.", 380, 18, setOf(Lugar.CAFETERIA, Lugar.PANADERIA), setOf(TipoComida.DESAYUNO)),
    Opcion("empanada-fruta", "Una empanada + una fruta", "Mejor horneada. Si solo hay frita, una, no tres.", 300, 8, setOf(Lugar.CAFETERIA), setOf(TipoComida.SNACK)),
    Opcion("tinto", "Tinto o aromática sin azúcar", "Para cuando es ansiedad o sueño, no hambre.", 5, 0, setOf(Lugar.CAFETERIA, Lugar.PANADERIA, Lugar.TIENDA, Lugar.CASA, Lugar.RESTAURANTE, Lugar.RAPIDA), setOf(TipoComida.SNACK)),
    Opcion("huevos-casa", "3 huevos revueltos con tomate y cebolla + arepa + fruta", "Con poquito aceite.", 450, 21, setOf(Lugar.CASA), setOf(TipoComida.DESAYUNO, TipoComida.CENA)),
    Opcion("avena-casa", "Avena en hojuelas con leche, banano y canela", "Media taza de avena. Sin azúcar: el banano ya endulza.", 380, 15, setOf(Lugar.CASA), setOf(TipoComida.DESAYUNO)),
    Opcion("proteina-arroz", "Pollo o carne (150 g) + una taza de arroz + ensalada", "Mide el arroz con una taza, no a ojo.", 600, 45, setOf(Lugar.CASA), setOf(TipoComida.ALMUERZO, TipoComida.CENA)),
    Opcion("atun-verduras", "Atún con verduras salteadas + una arepa", "Cena rápida de 10 minutos.", 350, 30, setOf(Lugar.CASA), setOf(TipoComida.CENA, TipoComida.ALMUERZO)),
    Opcion("lentejas", "Lentejas o fríjoles + media de arroz + ensalada + huevo", "Una taza de grano. Llena mucho y es barato.", 550, 28, setOf(Lugar.CASA), setOf(TipoComida.ALMUERZO)),
)

val EVITAR = mapOf(
    Lugar.TIENDA to listOf(
        "Gaseosa normal o té frío: una botella de 400 ml son unas 170 kcal de azúcar.",
        "Jugos de caja: casi tanta azúcar como la gaseosa.",
        "Perro caliente o empanadas del calentador.",
        "Papas, chitos y demás paquetes.",
        "Ponqués, galletas dulces y chocolatinas.",
        "Café grande con leche entera y azúcar.",
    ),
    Lugar.RESTAURANTE to listOf(
        "Doble carbohidrato: arroz, papa, plátano y arepa en el mismo plato.",
        "Chicharrón, carne apanada o bandeja paisa como algo de diario.",
        "El jugo del menú con azúcar. Pídelo sin azúcar o toma agua.",
        "Sopa espesa más el seco completo.",
    ),
    Lugar.PANADERIA to listOf(
        "Buñuelos, pandeyucas y pandebonos en serie: cada uno ronda 150 a 200 kcal.",
        "Croissant, roscón y mantecada.",
        "Chocolate con azúcar y queso.",
        "Gaseosa con el pan.",
    ),
    Lugar.RAPIDA to listOf(
        "Agrandar el combo.",
        "Papas fritas y aros de cebolla.",
        "Salsas: un sobre de rosada o mayonesa suma más de 100 kcal.",
        "Salchipapa y picadas.",
        "Malteadas y bebidas con azúcar.",
    ),
    Lugar.CAFETERIA to listOf(
        "Empanadas fritas de a tres.",
        "Papitas con gaseosa entre clases.",
        "Pasteles de hojaldre.",
        "Café con mucha azúcar.",
    ),
    Lugar.CASA to listOf(
        "Comer directo de la olla o del paquete: no sabes cuánto comes.",
        "Fritar todo. Mejor plancha, horno o freidora de aire.",
        "Cenar justo antes de dormir.",
    ),
)

val CONSEJOS = listOf(
    "Si te da hambre fuera de horario, toma un vaso de agua o un tinto y espera 10 minutos.",
    "Lleva una fruta o un maní pequeño en el morral: evita caer en la panadería.",
    "Empieza el plato por la proteína y la ensalada. El arroz, al final.",
    "Dormir menos de 6 horas sube el hambre al día siguiente.",
    "Caminar 30 minutos al día cuenta mucho mientras vuelves al gimnasio.",
    "La gaseosa cero no rompe la dieta. La normal sí.",
    "No te saltes el desayuno para \"ahorrar\": en la tarde se paga doble.",
    "Pide la salsa aparte y usa la mitad.",
    "Un día malo no daña la semana. Sigue con la siguiente comida.",
)

data class Tamano(val nombre: String, val ejemplo: String, val kcal: Int)

val TAMANOS = listOf(
    Tamano("Algo ligero", "Fruta, yogur, galletas", 200),
    Tamano("Comida normal", "Sánduche, arepa con huevo", 450),
    Tamano("Plato grande", "Corrientazo completo, hamburguesa con papas", 800),
    Tamano("Me pasé", "Combo agrandado, pizza, bandeja paisa", 1200),
)
