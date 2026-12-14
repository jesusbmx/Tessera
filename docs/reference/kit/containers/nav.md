# Nav

**Menu de navegacion**, lateral o de arriba: una lista de textos donde uno esta **elegido** (el que se ve en pantalla) y otros, los **enlaces**, solo hacen algo al
hacer clic (ayuda, comprar, acerca de).

| | |
|---|---|
| **Paquete** | `tessera.kit` |
| **Clase** | `Nav<T> extends Box<Nav<T>>` (un `JPanel` transparente con MigLayout adentro) |
| **Se crea con** | `Nav.<T>vertical()` / `Nav.<T>horizontal()` |
| **Importar** | `import tessera.kit.Nav;` |

**En una frase:** el menu lateral de una ventana principal. Reemplaza a las etiquetas armadas a mano (cursor de mano, color al pasar el mouse, color del
seleccionado) y a la variable que recordaba cual estaba elegido: la barra sabe cual esta elegido y avisa cuando cambia.

## Cuando usarlo

- El menu lateral de la ventana principal: cada elemento es una vista.
- Una barra de arriba con secciones (`Nav.horizontal()`).
- Enlaces del mismo menu que **no** son una vista (ayuda, comprar, acerca de): `link(...)`.

**Cuando no:** si el usuario elige entre contenidos con pestanas usa [`Tabs`](tabs.md); para elegir un valor de una lista corta dentro de un formulario,
[`ChoiceButton`](../widgets/choicebutton.md) o [`Combo`](../widgets/combo.md).

## Lo que se puede hacer

### Un menu lateral con sus vistas (todo en uno)

Cada elemento trae su **pagina** (un panel) y `Nav` se encarga de mostrarla: no hay que reemplazar paneles a mano ni un `switch`.

```java
final Nav<String> nav = Nav.<String>vertical()
    .gap(6).fontSize(16)
    .page("home", "Inicio", new HomePanel())
    .page("clients", "Clientes", "Lista de clientes", new ClientsPanel())   // con ayuda (tooltip)
    .page("reports", "Reportes", new ReportsPanel());

nav.setValue("home");                                           // elige por codigo y muestra su pagina
Page.create().left(nav).center(nav.content())                   // content() es donde se ve la pagina elegida
```

El valor de cada elemento (aqui un texto) sirve tambien para abrir una vista por nombre: `nav.contains(clave)` dice si existe y `nav.setValue(clave)` la
muestra (un enlace de la app, un atajo).

Para refrescar los datos de una pagina cada vez que se muestra, incluso al elegir de nuevo la que ya estaba:

```java
nav.onShow(page -> ((Refreshable) page).refresh());
```

`onChange`, en cambio, solo avisa cuando cambia lo elegido.

### Solo el menu (sin paginas)

Con `item(valor, texto)` el elemento solo se elige y `onChange` avisa; el contenido lo muestras tu (por ejemplo con [`Pages`](pages.md)).

```java
enum Screen { HOME, CLIENTS }

final Nav<Screen> nav = Nav.<Screen>vertical()
    .item(Screen.HOME, "Inicio")
    .item(Screen.CLIENTS, "Clientes")
    .onChange(screen -> show(screen));
```

### Enlaces que no cambian lo elegido

```java
Nav.<Screen>vertical()
    .item(Screen.HOME, "Inicio")
    .link("Centro de ayuda", () -> openUrl(HELP_URL))           // corre la accion; Inicio sigue elegido
    .link("Soporte", "Enviar datos a soporte", this::openSupport)
```

Un `link` nunca queda elegido y no avisa a `onChange`.

### Con iconos

```java
Nav.<Screen>vertical()
    .link("Licencia", this::openLicense).icon("app/img/key.svg", 24)
    .link("Comprar", this::openBuy).icon("app/img/card.svg", 24)
```

`icon(...)` se aplica al **ultimo** elemento agregado. Para un enlace que sale de la app, el icono va despues del texto con `iconAfter(...)`:

```java
.link("Centro de ayuda", this::openHelp).iconAfter("app/img/link.svg", 18)
```

### Sobre un fondo oscuro

```java
Nav.<Screen>vertical()
    .foreground(Theme.palette().onBanner)                       // texto del banner
    .selectedForeground(Color.decode("#18C69C"))                // el elegido
    .item(Screen.HOME, "Inicio")
```

Sin colores, el texto es el del tema y el elegido toma el acento del tema (`Theme.accent()`), asi que sigue al tema que se instale.

### En fila (una barra de arriba)

```java
Nav.<Screen>horizontal().gap(12)
    .item(Screen.HOME, "Inicio").item(Screen.CLIENTS, "Clientes")
    .glue()                                                     // lo que sigue queda a la derecha
    .link("Salir", this::exit)
```

## Referencia

| Metodo | Que hace |
|---|---|
| `Nav.<T>vertical()` / `Nav.<T>horizontal()` | menu en columna / en fila (4 px entre elementos) |
| `page(valor, texto[, ayuda], panel)` | un elemento que se **elige** y muestra ese panel en `content()` |
| `content()` | el lugar donde se ve la pagina elegida (se pone en la ventana junto al menu) |
| `item(valor, texto)` · `item(valor, texto, ayuda)` | un elemento que se **elige**, sin pagina |
| `link(texto, accion)` · `link(texto, ayuda, accion)` | un enlace: corre la accion, no se elige |
| `icon(recurso, tam)` · `icon(Icon)` | icono del **ultimo** elemento agregado, a la izquierda del texto |
| `iconAfter(recurso, tam)` · `iconAfter(Icon)` | icono del **ultimo** elemento agregado, a la derecha del texto |
| `glue()` | hueco elastico: lo que se agregue despues queda al final (abajo o a la derecha) |
| `children(c...)` | un componente propio (un `Separator`, un titulo) en el mismo orden |
| `gap(px)` · `padding(...)` | espacio entre elementos y margen del menu (como en `Row` y `Col`) |
| `itemPadding(arriba, izq, abajo, der)` | margen alrededor del texto de cada elemento (4, 12, 4, 12) |
| `fontSize(n)` · `bold()` | tamano de la letra / negrita de todos los elementos |
| `foreground(c)` · `selectedForeground(c)` | color normal y del elegido |
| `hoverForeground(c)` · `hoverSelectedForeground(c)` | color con el mouse encima (por omision, el mismo mas claro) |
| `onChange(Consumer<T>)` · `onChange(Runnable)` | cuando cambia lo elegido, tambien si se elige por codigo |
| `onShow(Consumer<Component>)` | cada vez que se muestra una pagina (tambien al elegir de nuevo la que ya estaba): para refrescarla |
| `getValue()` · `getValue(porDefecto)` · `hasValue()` · `is(v)` · `contains(v)` | lo elegido / si existe un elemento con ese valor |
| `setValue(v)` | elige por codigo y muestra su pagina; `null` deja sin eleccion; un valor que no existe se ignora |

Los ajustes (`fontSize`, `bold`, colores, `itemPadding`) alcanzan a todos los elementos, tambien a los agregados antes. Los colores que no se pidan se leen del tema al
pintar. Todo el renglon de un elemento es clicable (en una columna cada elemento ocupa el ancho completo) y solo el boton izquierdo del mouse actua.

## Errores comunes

- **Elegir otra vez el que ya esta elegido no avisa a `onChange`**: solo corre cuando cambia. Si tiene pagina, se vuelve a mostrar y corre `onShow`: ahi va el refresco.
- Un elemento con `item(...)` (sin pagina) deja a la vista la pagina anterior; si todos tienen pagina, `content()` siempre muestra la del elegido.
- `setValue(v)` con un valor que no se agrego como `item` no hace nada (y los `link` no tienen valor).
- `icon(...)` e `iconAfter(...)` antes de agregar un elemento lanzan `IllegalStateException`: van **despues** de `item(...)` o `link(...)`.
- `Nav` muestra el contenido solo de los elementos agregados con `page(...)`; con `item(...)` solo avisa (`onChange`) y el contenido lo muestras tu.

## Ver tambien

- [`Tabs`](tabs.md) · [`Pages`](pages.md) · [`Page`](page.md) · [`ChoiceButton`](../widgets/choicebutton.md)
- [Referencia del kit](../README.md): ideas base y metodos comunes (`Styled`, `Clickable`, `Box`).
- [Contenedores](README.md): la tabla "que uso para cada cosa" y todos los contenedores.
- [Lo comun a los contenedores (`Box`)](box.md): `gap`, `padding`, `children`, tamano fijo y ocultar.
