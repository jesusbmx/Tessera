# Nav

**Menu de navegacion**, lateral o de arriba: una lista de textos donde uno esta **elegido** (el que se ve en pantalla) y otros, los **enlaces**, solo hacen algo al
hacer clic (ayuda, comprar, acerca de).

| | |
|---|---|
| **Paquete** | `tessera.kit` |
| **Clase** | `Nav<T> extends Box<Nav<T>>` (un `JPanel` transparente con MigLayout adentro) |
| **Se crea con** | `Nav.<T>vertical()` / `Nav.<T>horizontal()` |
| **Elementos** | objetos sueltos: `Nav.item(..)` / `Nav.page(..)` (`NavItem<T>`) y `Nav.link(..)` (`NavLink`), que se agregan con `add(..)` |
| **Importar** | `import tessera.kit.Nav;` |

**En una frase:** el menu lateral de una ventana principal. Reemplaza a las etiquetas armadas a mano (cursor de mano, color al pasar el mouse, color del
seleccionado) y a la variable que recordaba cual estaba elegido: la barra sabe cual esta elegido y avisa cuando cambia.

## Cuando usarlo

- El menu lateral de la ventana principal: cada elemento es una vista.
- Una barra de arriba con secciones (`Nav.horizontal()`).
- Enlaces del mismo menu que **no** son una vista (ayuda, comprar, acerca de): `Nav.link(...)`.

**Cuando no:** si el usuario elige entre contenidos con pestanas usa [`Tabs`](tabs.md); para elegir un valor de una lista corta dentro de un formulario,
[`ChoiceButton`](../widgets/choicebutton.md) o [`Combo`](../widgets/combo.md).

## La idea: elementos sueltos

Cada elemento del menu es un **objeto propio** que se crea con `Nav.page(..)`, `Nav.item(..)` o `Nav.link(..)`, se configura solo (ayuda, icono, color) y se agrega
con `add(..)`. El menu no sabe de iconos ni de colores de un elemento en particular: cada uno trae lo suyo.

```java
Nav.<String>vertical()
    .add(Nav.page("home", "Inicio", new HomePanel()))
    .add(Nav.link("Ayuda", this::openHelp).iconAfter("app/img/link.svg", 18).foreground(Color.GRAY))
```

| Se crea con | Tipo | Que es |
|---|---|---|
| `Nav.page(valor, texto, panel)` | `NavItem<T>` | se **elige** y muestra su panel en `content()` |
| `Nav.item(valor, texto)` | `NavItem<T>` | se **elige**, sin panel (el contenido lo muestras tu) |
| `Nav.link(texto, accion)` | `NavLink` | corre la accion; nunca queda elegido |

Lo que se le puede pedir a **cada elemento** (todo encadenable, en cualquier orden; lo que no se pida lo decide el menu):

| Metodo | Que hace |
|---|---|
| `tip(texto)` | ayuda breve al dejar el mouse encima |
| `icon(recurso, tam)` · `icon(Icon)` | icono a la izquierda del texto |
| `iconAfter(recurso, tam)` · `iconAfter(Icon)` | icono a la derecha del texto (un enlace que sale de la app) |
| `foreground(c)` · `selectedForeground(c)` | color propio, normal y elegido (el del mouse encima es ese mismo, mas claro) |
| `bold()` · `fontSize(n)` | letra propia |
| `getText()` | el texto |
| `value` · `page` (solo `NavItem`) | el valor y el panel, como campos publicos |

## Lo que se puede hacer

### Un menu lateral con sus vistas (todo en uno)

Cada elemento trae su **pagina** (un panel) y `Nav` se encarga de mostrarla: no hay que reemplazar paneles a mano ni un `switch`.

```java
final Nav<String> nav = Nav.<String>vertical()
    .gap(6).fontSize(16)
    .add(Nav.page("home", "Inicio", new HomePanel()))
    .add(Nav.page("clients", "Clientes", new ClientsPanel()).tip("Lista de clientes"))
    .add(Nav.page("reports", "Reportes", new ReportsPanel()));

nav.setValue("home");                                           // elige por codigo y muestra su pagina
Page.create().left(nav).center(nav.content())                   // content() es donde se ve la pagina elegida
```

El valor de cada elemento (aqui un texto) sirve tambien para abrir una vista por nombre: `nav.contains(clave)` dice si existe y `nav.setValue(clave)` la
muestra (un enlace de la app, un atajo).

Para refrescar los datos de una pagina cada vez que se muestra, incluso al elegir de nuevo la que ya estaba (`entry` es el `NavItem`: `entry.page`, `entry.value`):

```java
nav.onShow(entry -> ((Refreshable) entry.page).refresh());
```

`onChange`, en cambio, solo avisa cuando cambia lo elegido.

### Solo el menu (sin paginas)

Con `Nav.item(valor, texto)` el elemento solo se elige y `onChange` avisa; el contenido lo muestras tu (por ejemplo con [`Pages`](pages.md)).

```java
enum Screen { HOME, CLIENTS }

final Nav<Screen> nav = Nav.<Screen>vertical()
    .add(Nav.item(Screen.HOME, "Inicio"))
    .add(Nav.item(Screen.CLIENTS, "Clientes"))
    .onChange(screen -> show(screen));
```

### Enlaces que no cambian lo elegido

```java
Nav.<Screen>vertical()
    .add(Nav.item(Screen.HOME, "Inicio"))
    .add(Nav.link("Centro de ayuda", () -> openUrl(HELP_URL)))                  // corre la accion; Inicio sigue elegido
    .add(Nav.link("Soporte", this::openSupport).tip("Enviar datos a soporte"))
```

Un enlace nunca queda elegido y no avisa a `onChange`.

### Con iconos

```java
Nav.<Screen>vertical()
    .add(Nav.link("Licencia", this::openLicense).icon("app/img/key.svg", 24))
    .add(Nav.link("Comprar", this::openBuy).icon("app/img/card.svg", 24))
    .add(Nav.link("Centro de ayuda", this::openHelp).iconAfter("app/img/link.svg", 18))   // despues del texto
```

### Un elemento distinto a los demas

Lo del menu vale para todos; un elemento puede traer lo suyo:

```java
.add(Nav.link("Comprar PRO", this::openBuy).foreground(Color.ORANGE).bold())
```

Con un color propio, el mouse encima aclara **ese** color (el `hoverForeground` del menu es para los que no traen uno).

### Reusar un elemento armado

Como son objetos, una funcion puede armarlos y dejar el menu corto:

```java
private static NavLink web(String text, String url) {
    return Nav.link(text, () -> openUrl(url)).iconAfter("app/img/link.svg", 18);
}

nav.add(web("Nuestros productos", PORTAL_URL)).add(web("Centro de ayuda", HELP_URL));
```

### Separar grupos

`Nav.separator()` es una linea fina entre las vistas y los enlaces (u otros grupos); va en la cadena como un elemento mas:

```java
Nav.<String>vertical()
    .add(Nav.page("home", "Inicio", new HomePanel()))
    .add(Nav.page("tools", "Herramientas", new ToolsPanel()))
    .add(Nav.separator())                                       // una linea entre los dos grupos
    .add(Nav.link("Ayuda", this::openHelp))
```

Mide 10 px de alto (contando el aire de arriba y de abajo) y su gris es translucido, asi que se ve bien sobre fondo claro y sobre el banner oscuro. Para otro color o
altura es un [`Separator`](separator.md) normal: `Nav.separator().color(Color.GRAY).height(16)`.

Mas en general, `add(..)` acepta **cualquier `JComponent`** (un separador, un titulo de seccion, una etiqueta propia): el menu lo acomoda a todo el ancho en una columna
y no lo elige ni lo conecta al mouse.

```java
.add(Label.muted("CUENTA").small())                             // un titulo de seccion
```

En un menu en fila la linea va vertical: `.add(Separator.vertical().height(18))`.

### Sobre un fondo oscuro

```java
Nav.<Screen>vertical()
    .foreground(Theme.palette().onBanner)                       // texto del banner
    .selectedForeground(Color.decode("#18C69C"))                // el elegido
    .add(Nav.item(Screen.HOME, "Inicio"))
```

Sin colores, el texto es el del tema y el elegido toma el acento del tema (`Theme.accent()`), asi que sigue al tema que se instale.

### En fila (una barra de arriba)

```java
Nav.<Screen>horizontal().gap(12)
    .add(Nav.item(Screen.HOME, "Inicio")).add(Nav.item(Screen.CLIENTS, "Clientes"))
    .glue()                                                     // lo que sigue queda a la derecha
    .add(Nav.link("Salir", this::exit))
```

## Referencia del menu

| Metodo | Que hace |
|---|---|
| `Nav.<T>vertical()` / `Nav.<T>horizontal()` | menu en columna / en fila (4 px entre elementos) |
| `add(NavItem)` · `add(NavLink)` | agrega un elemento (un elemento vive en un solo menu) |
| `add(JComponent)` · `Nav.separator()` | agrega un componente propio en su lugar de la cadena / una linea que separa grupos |
| `Nav.page(valor, texto, panel)` · `Nav.item(valor, texto)` · `Nav.link(texto, accion)` | crean los elementos (estaticos, no necesitan un menu) |
| `content()` | el lugar donde se ve la pagina elegida (se pone en la ventana junto al menu) |
| `glue()` | hueco elastico: lo que se agregue despues queda al final (abajo o a la derecha) |
| `children(c...)` | un componente propio (un `Separator`, un titulo) en el mismo orden |
| `gap(px)` · `padding(...)` | espacio entre elementos y margen del menu (como en `Row` y `Col`) |
| `itemPadding(arriba, izq, abajo, der)` | margen alrededor del texto de cada elemento (4, 12, 4, 12) |
| `fontSize(n)` · `bold()` | tamano de la letra / negrita de todos los elementos |
| `foreground(c)` · `selectedForeground(c)` | color normal y del elegido |
| `hoverForeground(c)` · `hoverSelectedForeground(c)` | color con el mouse encima (por omision, el mismo mas claro) |
| `onChange(Consumer<T>)` · `onChange(Runnable)` | cuando cambia lo elegido, tambien si se elige por codigo |
| `onShow(Consumer<NavItem<T>>)` | cada vez que se muestra una pagina (tambien al elegir de nuevo la que ya estaba): para refrescarla |
| `getValue()` · `getValue(porDefecto)` · `hasValue()` · `is(v)` · `contains(v)` | lo elegido / si existe un elemento con ese valor |
| `setValue(v)` | elige por codigo y muestra su pagina; `null` deja sin eleccion; un valor que no existe se ignora |

Los ajustes del menu (`fontSize`, `bold`, colores, `itemPadding`) alcanzan a todos los elementos, tambien a los agregados antes; un elemento puede pisarlos con los suyos.
Los colores que no se pidan se leen del tema al pintar. Todo el renglon de un elemento es clicable (en una columna cada elemento ocupa el ancho completo) y solo el
boton izquierdo del mouse actua.

## Errores comunes

- **Elegir otra vez el que ya esta elegido no avisa a `onChange`**: solo corre cuando cambia. Si tiene pagina, se vuelve a mostrar y corre `onShow`: ahi va el refresco.
- Un elemento con `Nav.item(...)` (sin pagina) deja a la vista la pagina anterior; si todos tienen pagina, `content()` siempre muestra la del elegido.
- `setValue(v)` con un valor que no se agrego como `item` o `page` no hace nada (y los `link` no tienen valor).
- **Un elemento no se agrega a dos menus**: `add(..)` lanza `IllegalStateException`. Crea uno nuevo para cada `Nav` (una funcion que lo arme, como `web(..)` arriba).
- `Nav.item(null, ..)` y `Nav.page(.., null)` lanzan `NullPointerException`: el valor y el panel son obligatorios.
- `Nav` muestra el contenido solo de los elementos creados con `Nav.page(...)`; con `Nav.item(...)` solo avisa (`onChange`) y el contenido lo muestras tu.
- El tipo del valor lo fija el menu (`Nav<String>` solo acepta `NavItem<String>`); los enlaces no tienen valor y entran en cualquier menu.

## Ver tambien

- [`Tabs`](tabs.md) · [`Pages`](pages.md) · [`Page`](page.md) · [`ChoiceButton`](../widgets/choicebutton.md)
- [Referencia del kit](../README.md): ideas base y metodos comunes (`Styled`, `Clickable`, `Box`).
- [Contenedores](README.md): la tabla "que uso para cada cosa" y todos los contenedores.
- [Lo comun a los contenedores (`Box`)](box.md): `gap`, `padding`, `children`, tamano fijo y ocultar.
