# Tessera: guia para IA y devs nuevos

Libreria de UI para Swing (Java 8, FlatLaf 3.7 + MigLayout). Lee este archivo en vez de recorrer los fuentes:
es la referencia completa de la API. Detalle y ejemplos: Javadoc de cada clase (cortas, con `<pre>` de uso).

## Reglas del proyecto
- Java 8: sin `var`, sin `List.of`, sin records. Compilar: `./build.sh` (o `./build.ps1`). Pruebas de humo, sin ventanas: `./build.sh --test` (o `./build.ps1 -Test`); corren antes de cambiar `Theme`, `Palette`, bordes o `Card`. Ademas se mira el Showcase con `--demo`.
- Sin dependencias externas fuera de FlatLaf, JSVG y MigLayout. Nada especifico de una app (nombres, rutas, claves de idioma) dentro de la libreria.
- Codigo y comentarios en espanol; mantener el estilo del archivo (2 espacios de indentacion).
- Sin datos sensibles (nombres de empresas, correos, URLs, claves) en codigo, docs ni ejemplos: el proyecto puede ser open source.
- Al agregar un widget o contenedor: Javadoc corto con ejemplo, metodos encadenables, sin cambiar la firma de lo que ya existe (las apps lo usan).

## Mapa
```
tessera.kit         contenedores y widgets (lo que mas se usa)
tessera.theme       Theme (instala el tema), Palette (los colores de un tema: LIGHT, DARK, UBUNTU, UBUNTU_DARK), Variant, Icons (SVG o imagen con `Icons.of`, switch)
tessera.notify      Notification (apiladas), Toast (una a la vez)
tessera.app         TrayDock (bandeja + Dock macOS), WindowPrefs (tamano de ventanas), Preview/Previewer (ver una pantalla sin la app)
tessera.components  modelos/renderers/bordes/validacion sueltos
```

## Tema (una vez, antes de crear ventanas)
```java
Theme.builder().accent("#1976D2").primary("#1976D2").panelBackground("#F7F6F3")
     .surface("#FFFFFF").cardLine("#E4E1D9").arc(12).install();

Theme.dark().install();       // temas listos: light() dark() ubuntu() ubuntuDark(); devuelven un Builder (se ajustan: Theme.dark().accent("#4F9EFF").install())
```
**Temas listos y paleta**: cada tema es una constante de `tessera.theme.Palette` (`LIGHT DARK UBUNTU UBUNTU_DARK`: fondos, tarjetas, texto secundario, filas, banners, acento, variantes y si es oscuro). `Theme.light()` = `Theme.builder().palette(Palette.LIGHT)`; `Theme.builder().palette(p).accent(..)` parte de una paleta y la ajusta. `Theme.builder()` solo, sin paleta, cambia lo que se le pide y conserva el resto. Los oscuros (`FlatDarkLaf`) y Ubuntu activan `tintControls()` (radios, casillas, barras y seleccion con el acento). `Theme.isDark()` dice si es oscuro. Elegir el tema **al arrancar**: los widgets leen la paleta al crearse.
**Variantes de color** (`tessera.theme.Variant`: `PRIMARY SECONDARY SUCCESS DANGER WARNING INFO LIGHT DARK`, como Bootstrap): `PRIMARY` sigue al tema, el resto trae su color; se cambian con `.success("#2E7D32")`, `.danger(..)`, `.warning(..)`, `.info(..)`, `.secondary(..)`, `.light(..)`, `.dark(..)` o `.variant(Variant, color)` del builder. El texto sobre el color se elige solo (blanco u oscuro).
Fuente Inter empaquetada por defecto; `.font("Segoe UI")` usa una del sistema. `Theme.fontFamily()`, `Theme.accent()` para codigo propio. `arc` afecta botones, campos y barras, **no** a `Card` (fijo en 12). `accent` hoy no cambia el color de radios, casillas ni barras de progreso (workaround y detalle en docs/guides/customizing.md).
Despues de `install()` la app ajusta lo suyo con `UIManager.put(...)`. La paleta instalada se lee con `Theme.palette()` (`.primary .surface .cardLine .banner .onBanner .muted .line .rowOdd .rowEven .rowSelected`, solo lectura); los temas listos son `Palette.LIGHT/DARK/UBUNTU/UBUNTU_DARK` (`Theme.light()/dark()/ubuntu()/ubuntuDark()`). Un color se cambia con `Theme.builder()`, no asignandolo.

## Kit: contenedores
Todos son `JPanel` transparentes con MigLayout adentro (no hace falta saber MigLayout). Todos: `.padding(todo)`, `.padding(vert, horiz)`,
`.padding(arriba, izq, abajo, der)`, `.paddingVertical(px)` / `.paddingHorizontal(px)` (cambian solo ese eje y conservan el otro), `.padding()` (devuelve una copia `Insets`), `.children(...)`, `.build()`.
Todo lo que hace cada contenedor, **con una imagen por cosa**, esta en [docs/reference/kit/containers/README.md](docs/reference/kit/containers/README.md) (tabla "que uso para cada cosa") y lo que comparten todos en [box.md](docs/reference/kit/containers/box.md).

| Clase | Uso |
|---|---|
| `Row.gap(n)` | hijos en fila. `.fill(c...)` ocupan el ancho que sobra, `.fillBoth`, `.fillEqual`, `.glue()` empuja lo siguiente a la derecha, `.top()`, `.center()` |
| `Col.gap(n)` | hijos en columna; todo ocupa el ancho salvo botones y JLabel. `.start(c)` ancho natural, `.fill(c)`, `.fillBoth(c)` ocupa tambien el alto, `.glue()` |
| `Stack.fill/start/end/center(c...)` | alternativas una encima de otra; los ocultos no ocupan espacio |
| `Grid.gap(n)` | `.row(celdas...)` filas de columnas alineadas; `.columnGap(px)`, `.columnGap(despues, px)` |
| `Form.create()` | `.row("Etiqueta", campo)`, `.row(JComponent, campo)`, `.rowTop(..)`, `.wide(c)`, `.field(c)`, `.space(px)`, `.labelGap(px)`, `.labelsRight()` |
| `Card.create(titulo)` | bloque con fondo suave y borde redondeado: `.icon(res)`, `.subtitle(txt)`, `.gap(n)`, `.background(color)` (relleno propio; por omision `Theme.palette().surface`, y no la vuelve opaca); `Card.section(titulo)` = compacto; `Card.create()` sin titulo; `Card.create(JComponent)` titulo propio |
| `Header.create(titulo, descripcion)` | banner oscuro de pasos de asistente; `.subtitle(..)`, `.corner(comp)` componente a la derecha del titulo |
| `Footer.of(botones...)` | barra de botones alineada a la derecha |
| `Page.create()` | `.top() .center() .bottom() .left() .right()`, `.minWidth(px)`, `.build()` (BorderLayout) |
| `Pages.create()` | `.page(nombre, c)`, `.show(nombre)` (CardLayout) |
| `Scroll.of(c)` | `.noBorder()`, `.rounded()` / `.rounded(radio)` (esquinas redondeadas, margen del fondo del contenedor), `.vertical()`, `.step(px)` |
| `Tabs.create()` | `.tab(titulo, c)`, `.tab(titulo, icono, c)` |
| `Nav.<T>vertical()` / `.horizontal()` | menu de navegacion (lateral o de arriba): los elementos son objetos sueltos que se agregan con `.add(..)`: `Nav.page(valor, texto, panel)` se elige y muestra su panel en `content()`, `Nav.item(valor, texto)` se elige sin panel, `Nav.link(texto, accion)` solo corre la accion, `Nav.separator()` es una linea entre grupos (`.add(..)` acepta tambien cualquier `JComponent`); cada elemento se configura solo: `.tip(..) .icon(res, tam) .iconAfter(res, tam) .foreground(c) .selectedForeground(c) .bold() .fontSize(n)`. El menu: `.glue()`, `.onChange(Consumer<T>\|Runnable)` (tambien al elegir por codigo), `.onShow(entry -> ..entry.page..)` (cada vez que se muestra una pagina), `getValue() setValue(v) is(v) hasValue() contains(v)`; `.foreground .selectedForeground .hoverForeground .fontSize .bold .itemPadding .gap` |
| `Split.horizontal(a, b)` / `.vertical` | `.divider(px)`, `.weight(0..1)` |
| `Separator.horizontal()/vertical()` | linea fina |

## Kit: widgets
Extienden el de Swing (`JTextField txt = Input.text()...` sigue siendo un JTextField), con metodos encadenables.
- **Todos (`Styled`)**: `.tip(txt)` `.bold()` `.fontSize(n)` `.font(f)` `.color(c)` `.background(c)` `.enabled(b)` `.visible(b)` `.name(s)` `.width(px)` `.height(px)`
- **Botones y casillas (`Clickable`)**: `.onClick(Runnable|ActionListener)` `.icon(res, size)|.icon(Icon)` `.iconGap(n)` `.selected(b)`
- `Label.text/title/field/muted(txt)` y por color `Label.primary/secondary/success/danger/warning/info/light/dark(txt)` (+ `.variant(v)`; igual en `Hint` y `Toggle`) (+ `.icon .small() .center() .right() .padding(t,l,b,r) .onClick(Runnable)`) · `Hint.of(txt)` / `Hint.ofHtml(txt)` ayuda gris que se parte al ancho que reciba (`.width(px)` es solo el ancho que *pide*: en `Col`/`Card`/`Form`/`Row` se estira)
- `Button.of(txt)` / `Button.primary(txt)` (+ `secondary success danger warning info light dark`, `Button.outline(Variant, txt)`, `.variant(v)`, `.outline(v)`) · `Check.of` · `Radio.of` (+ `Radio.group(...)`) · `Toggle.of` (+ `Toggle.group(...)`) · `Switch.of` interruptor estilo iOS
- `Input.text()` / `Input.password()` / `Input.area(filas)` → `.placeholder(txt) .columns(n) .editable(b) .onChange(Runnable) .onEnter(listener)`; `TextArea.wrap()`
- `Combo.of(items...)` / `Combo.empty()` → `.onChange .maxRows .editable` · `Spinner.integer(v,min,max,paso)` / `.decimal(...)` → `.onChange`
- **Botones que abren un menu** (extienden `PopupButton`: `.color .arrowLeft .noArrow .icon(res,tam) .iconGap .menu()`): `ChoiceButton.<T>of()` elige **una** y el boton la muestra → `.placeholder .option(valor, texto[, ayuda]) .optionEnabled(valor, b[, ayuda]) .onChange(Consumer<T>|Runnable)`, `getValue() setValue(v) is(v) hasValue() getValueTip()` · `MultiChoiceButton.<T>of(texto)` marca **varias** → `.option .checked(v) .onChange(Consumer<Set<T>>|Runnable)`, `getValues() isChecked(v) setChecked(v,b) setValues(c)` · `MenuButton.of(texto)` **acciones**, no queda nada elegido → `.item(texto, accion) .item(MenuItem) .title .separator .clear .onOpen(Consumer<Menu>)`. Sin boton (clic derecho): `Menu.create().item(..).title(..).separator()` + `menu.show(comp, x, y)` / `menu.showBelow(comp)`; `MenuItem.of(texto, accion)` → `.icon .iconRight .padding .accelerator(KeyStroke) .onClick`, `MenuItem.title(texto)`. `Menu` y `MenuItem` chocan con `java.awt`: imports explicitos. Cual usar y ejemplos con imagenes: [docs/guides/menus.md](docs/guides/menus.md). Que widget elegir (Check/Switch/Toggle, Radio/Combo/ChoiceButton, Input/TextArea/Spinner...) y que widget avisa de un cambio hecho por codigo: [docs/guides/widgets.md](docs/guides/widgets.md)
- `Table.of(model)` → `.rowHeight(px) .singleSelection() .onSelect(Runnable) .columnWidth(col, px)` (dentro de un `Scroll`)
- Utilidades: `Metrics.px(n)` (escala con el zoom), `Metrics.font(size, bold)`, `Buttons.group(botones...)`, `Buttons.primary(boton)` / `.variant(boton, v)` / `.outline(boton, v)` para un boton de Swing ya creado, `Layout.fill(c, horizontal, vertical)` (ocupar el espacio que sobra).
- Si algo es muy puntual: `contenedor.add(comp, "growx, wrap")` acepta restricciones MigLayout crudas (evitarlo).

## Patron de una pantalla
```java
public class MiPanel extends JPanel {
  // ... logica arriba (campos de estado, metodos, handlers) ...

  // ---------------------------------------------------------------------
  // UI: widgets y construcción de la pantalla
  // Cada bloque lleva sus campos (widgets) justo encima del método que lo arma:
  // campos del bloque -> método del bloque. Empieza en buildUI() y sigue el orden
  // en que se usan. La lógica (eventos, datos, etc.) va fuera de esta zona.
  // ---------------------------------------------------------------------

  private final Input txtName = Input.text().placeholder("Nombre");
  private final Button btnSave = Button.primary("Guardar").onClick(this::onSave);

  private void buildUI() {
    setLayout(new BorderLayout());
    add(Page.create().top(Header.create("Titulo", "Descripcion"))
        .center(Card.create("Datos").children(Form.create().row("Nombre", txtName)))
        .bottom(Footer.of(btnSave)).build());
  }
}
```
Reglas: los campos de cada bloque van justo encima del metodo que lo arma (si hay varios bloques: campos -> metodo, campos -> metodo);
un campo que usa otro va despues de el (orden de inicializacion de Java); eventos con `.onClick(this::metodo)`; si el original reaccionaba a `setSelected` por codigo usa `ItemListener`
(onClick solo atiende clics del usuario) y registralo despues de armar la pantalla; iconos SVG con `Icons.of`/`Icons.svg`;
textos de la app con su propio sistema de idiomas (la libreria no trae uno).

## Avisos
```java
new Notification.Builder("id.unico").setTitle("Guardado").setMessage("Listo")
    .setStyle(Notification.Style.SUCCESS).setDuration(Notification.LENGTH_LONG)
    .setOnAction("Ver", n -> ...).setProgress(valor, max).show();      // mismo id = reemplaza
Notification.setAppName("Mi App");                                      // texto chico sobre el titulo
Toast.makeToast(ventana, "Copiado", Toast.Style.SUCCESS).show();       // uno a la vez, con cola
```
Estilos: `NORMAL SUCCESS ERROR WARNING`. Duraciones: `LENGTH_SHORT LENGTH_LONG LENGTH_INDEFINITE`.
`notification.setProgress(v, max)`, `.complete(titulo, msg, estilo, duracion)`, `.dismiss()`.

## Bandeja y ventanas
```java
TrayDock dock = TrayDock.create(imagen, "Mi App").onOpen(this::mostrar)
    .menu(() -> Arrays.asList(TrayDock.Item.title("Mi App"), TrayDock.Item.separator(), TrayDock.Item.of("Salir", this::salir)));
dock.install();  dock.refresh();  dock.remove();
TrayDock.onAppReopened(this::mostrar);                // macOS: clic en el Dock (Java 9+)

WindowPrefs.install("com.miapp.");                    // recuerda tamano de las ventanas del paquete
WindowPrefs.install(miStore, "com.miapp.");           // con almacen propio (interfaz WindowPrefs.Store)

@Preview public class MiPanel extends JPanel {        // vista previa: Run File en el IDE
  public static void main(String[] a) { Previewer.show(MiTema::install, MiPanel.class); }   // F5 la recrea; @Preview tambien en metodos estaticos con datos de muestra
}
```

## Componentes sueltos (`tessera.components`)
`BaseTableModel<T>` (modelo por columnas con lista de T) · `CheckableListModel<T>` (+ `CheckBoxCellRenderer` interno) · `ComboItem<K>` (etiqueta + valor)
· `CheckGroup<K>` (clave ↔ radios/checks) · `HighlightColumnRenderer`, `FlexibleColumnRenderer` (resaltar columnas) · `LabelListCell` (filas alternas)
· `ComboBoxRenderer` · `RoundedBorder` (builder: `RoundedBorder.of(14).line(c).margin(6,8,2,8).gutter(c)`; el trazo por omision es el del tema), `DashedBorder` · `ErrorProvider` (borde rojo) / `FloatingErrorProvider` (globo) con `setError(c, msg)`, `clear()`
(detalle y ejemplos de todos: [Componentes sueltos](docs/reference/components/README.md))
· `DragAndDrop` (soltar archivos) · `TextUndoRedoManager` · `TextPlaceholder` (placeholder para JTextArea de Swing puro; `Input.area(n).placeholder(..)` ya lo usa) · `PopupMenuExtension` · `WindowDragListener`.

## Recursos de la libreria
`tessera/fonts/Inter-*.ttf`, `tessera/img/switch_*.svg`, `info|warning_amber|success_green|error_red|arrow_down.svg`. Los iconos de la app van en los recursos
de la app (`"com/miapp/img/x.svg"`), no aqui.

## Trampas conocidas (verificadas)
- Imports **explicitos**: `Label`, `Button`, `List`, `TextArea` chocan con `java.awt` y `Stack` con `java.util`.
- Los colores salen de `Theme.palette()` (solo lectura) y se leen **al crear** cada widget: instalar otro tema despues no cambia lo ya creado. No existe `Kit`: `Metrics.px/font`, `Buttons.primary/variant/outline/group`, `Layout.fill`.
- Un color fijo en el codigo de una app (`new Color(250, 250, 250)`) no cambia con un tema oscuro: usar `Theme.palette()` o `UIManager.getColor(..)`.
- `Hint.of(txt)` y `Card.subtitle(txt)` meten el texto en `<html>`: escapar `<` y `&`.
- `Toast.LENGTH_INDEFINITE` solo se cierra con `dismiss()` o su accion (un clic no lo cierra).
- `ErrorProvider.setError` mueve el foco y muestra un `Toast`: marcar un solo error por pasada. `notIsEmail` devuelve `true` cuando **no** es correo.
- `CheckableListModel.configureList` quita los `MouseListener` previos de la lista. `CheckBoxCellRenderer` es interno (no publico).
- `WindowPrefs.install(store, paquetes...)`: el almacen va **primero**. Un `JDialog` suelto no se detecta: `WindowPrefs.remember(ventana, clave)`.

## Documentacion completa
Todo en Markdown dentro de `docs/` (sin sitio web); indice en [docs/README.md](docs/README.md).
- **Referencia, una pagina por componente** (imagen, cuando usarlo, todos los metodos, errores comunes): [docs/reference/README.md](docs/reference/README.md). Contenedores y widgets de `tessera.kit` en `docs/reference/kit/containers/<nombre>.md` y `docs/reference/kit/widgets/<nombre>.md` (por ejemplo `row.md`, `button.md`, `check.md`); `Theme`/`Icons` en `reference/theme/`; avisos en `reference/notify/`; bandeja y ventanas en `reference/app/`; el resto de piezas sueltas en `reference/components/`.
- **Guias**: [primeros pasos](docs/guides/getting-started.md) · [pantallas completas con enlace a cada pieza que usan](docs/guides/screens.md) · [combinar Row, Col y Stack](docs/guides/layout.md) · [recetas](docs/guides/recipes.md) · [personalizar](docs/guides/customizing.md) · [migrar](docs/guides/migrating.md) · [FAQ](docs/guides/faq.md).

## Personalizar y modificar
- Cambiar colores, esquinas, fuente, tema oscuro / Ubuntu, y que **no** se puede cambiar desde la app (ej. el radio de `Card` es fijo): [docs/guides/customizing.md](docs/guides/customizing.md) y [Palette](docs/reference/theme/palette.md).
- Convencion de pantallas con ejemplo completo: [docs/guides/screens.md](docs/guides/screens.md).
- Como esta hecha la libreria y como agregar o abrir cosas: [docs/guides/contributing.md](docs/guides/contributing.md).

## Pasar una app existente
Ver [docs/guides/migrating.md](docs/guides/migrating.md).
