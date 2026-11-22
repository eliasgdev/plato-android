# Plato (Android)

App personal para organizar el día: comidas, agenda y sueño.

- **Comidas**: meta de calorías y proteína, horario que se arma según la hora real en que te despiertas, y qué pedir en la tienda, la panadería, el corrientazo, la comida rápida o la cafetería.
- **Agenda**: bloques que se repiten (trabajo, estudio, concentración, ejercicio, dormir). Cada uno avisa con notificación o con una alarma que solo se apaga caminando o sacudiendo el celular. Los bloques de concentración pueden activar No molestar.
- **Sueño**: estima a qué hora te dormiste y te despertaste a partir de cuándo se prende y se apaga la pantalla (permiso de acceso al uso).
- **Progreso**: peso con gráfica, IMC y ritmo esperado.

Todo se guarda en el teléfono; la app no usa internet.

## Compilar e instalar

```bash
./gradlew testDebugUnitTest      # pruebas de la lógica
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Kotlin, Jetpack Compose, minSdk 29, targetSdk 36.

## Origen

Nació como una app web (PWA) de horarios de comida y pasó a nativa para poder leer el uso de la pantalla, programar alarmas exactas y usar los sensores del celular.
