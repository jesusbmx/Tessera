package tessera.test;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import tessera.kit.Nav;
import tessera.kit.NavItem;
import tessera.theme.Theme;

/** {@link Nav}: elegir por clic y por codigo, enlaces que no eligen, avisos y colores (normal, elegido, mouse encima). */
final class NavTests {

  private enum Screen { HOME, CLIENTS, REPORTS }

  private static final Color NORMAL = new Color(0xE0, 0xE0, 0xE0);
  private static final Color SELECTED = new Color(0x18, 0xC6, 0x9C);
  private static final Color HOVER = new Color(0xFF, 0xFF, 0xFF);
  private static final Color OWN = new Color(0x80, 0x20, 0x20);   // oscuro: al aclararlo cambia

  private NavTests() {
  }

  static void run(Checks t) {
    t.group("Nav: elegir, enlaces y avisos");
    Theme.light().install();

    final List<Screen> changes = new ArrayList<>();
    final List<String> links = new ArrayList<>();
    final Nav<Screen> nav = Nav.<Screen>vertical()
        .foreground(NORMAL).selectedForeground(SELECTED).hoverForeground(HOVER)
        .add(Nav.item(Screen.HOME, "Inicio"))
        .add(Nav.item(Screen.CLIENTS, "Clientes").tip("Lista de clientes"))
        .add(Nav.item(Screen.REPORTS, "Reportes"))
        .add(Nav.link("Ayuda", () -> links.add("ayuda")).tip("Abre la ayuda"))
        .onChange(changes::add);
    nav.setSize(300, 300);
    layout(nav);

    final JLabel home = label(nav, "Inicio");
    final JLabel clients = label(nav, "Clientes");
    final JLabel help = label(nav, "Ayuda");

    t.ok("al crearla no hay nada elegido", !nav.hasValue() && nav.getValue() == null);
    t.eq("getValue(valor) sin eleccion", Screen.HOME, nav.getValue(Screen.HOME));
    t.color("los elementos parten con el color normal", NORMAL, home.getForeground());
    t.eq("la ayuda (tip) llega a la etiqueta", "Lista de clientes", clients.getToolTipText());
    t.eq("un enlace tambien lleva su ayuda", "Abre la ayuda", help.getToolTipText());

    nav.setValue(Screen.HOME);
    t.eq("setValue elige", Screen.HOME, nav.getValue());
    t.ok("is(valor)", nav.is(Screen.HOME) && !nav.is(Screen.CLIENTS));
    t.eq("setValue avisa a onChange (por codigo)", 1, changes.size());
    t.color("el elegido toma el color de elegido", SELECTED, home.getForeground());
    t.color("los demas siguen con el normal", NORMAL, clients.getForeground());

    nav.setValue(Screen.HOME);
    t.eq("elegir el que ya esta elegido no avisa otra vez", 1, changes.size());

    press(clients, MouseEvent.BUTTON1);
    t.eq("un clic elige", Screen.CLIENTS, nav.getValue());
    t.eq("el clic avisa con el valor", Screen.CLIENTS, changes.get(changes.size() - 1));
    t.color("el anterior vuelve al color normal", NORMAL, home.getForeground());
    t.color("el nuevo toma el de elegido", SELECTED, clients.getForeground());

    press(clients, MouseEvent.BUTTON3);
    press(help, MouseEvent.BUTTON3);
    t.eq("el clic derecho no hace nada", 0, links.size());

    final int before = changes.size();
    press(help, MouseEvent.BUTTON1);
    t.eq("un enlace corre su accion", 1, links.size());
    t.eq("un enlace no cambia lo elegido", Screen.CLIENTS, nav.getValue());
    t.eq("un enlace no avisa a onChange", before, changes.size());

    nav.setValue(null);
    t.ok("setValue(null) deja la barra sin eleccion", !nav.hasValue());
    t.eq("y avisa con null", null, changes.get(changes.size() - 1));
    t.color("y el color vuelve al normal", NORMAL, clients.getForeground());

    final int count = changes.size();
    nav.setValue(Screen.HOME);
    nav.setValue(Screen.REPORTS);
    t.eq("dos cambios, dos avisos", count + 2, changes.size());

    // Un valor que no esta entre los elementos no cambia nada.
    final Nav<String> other = Nav.<String>vertical().add(Nav.item("a", "A"));
    other.setValue("z");
    t.ok("un valor que no existe se ignora", !other.hasValue());

    hover(t, nav);
    colors(t);
    entries(t);
    pages(t);
    layouts(t);
  }

  /** El mouse encima cambia el color y al salir lo devuelve; sobre el elegido usa el color de elegido con mouse. */
  private static void hover(Checks t, Nav<Screen> nav) {
    t.group("Nav: mouse encima");
    nav.setValue(Screen.CLIENTS);
    final JLabel home = label(nav, "Inicio");
    final JLabel clients = label(nav, "Clientes");

    fire(home, MouseEvent.MOUSE_ENTERED, MouseEvent.NOBUTTON);
    t.color("encima de uno normal: color de hover", HOVER, home.getForeground());
    fire(home, MouseEvent.MOUSE_EXITED, MouseEvent.NOBUTTON);
    t.color("al salir: el normal", NORMAL, home.getForeground());

    fire(clients, MouseEvent.MOUSE_ENTERED, MouseEvent.NOBUTTON);
    t.ok("encima del elegido: no es el normal ni el de hover", !clients.getForeground().equals(NORMAL)
        && !clients.getForeground().equals(HOVER));
    fire(clients, MouseEvent.MOUSE_EXITED, MouseEvent.NOBUTTON);
    t.color("al salir del elegido: el de elegido", SELECTED, clients.getForeground());
  }

  /** Cambiar un color o la letra de la barra despues de agregar los elementos tambien los alcanza. */
  private static void colors(Checks t) {
    t.group("Nav: ajustes despues de agregar elementos");
    final Nav<String> nav = Nav.<String>vertical().add(Nav.item("a", "A")).add(Nav.item("b", "B"));
    nav.setValue("a");
    final JLabel a = label(nav, "A");
    final JLabel b = label(nav, "B");

    nav.foreground(Color.RED).selectedForeground(Color.BLUE);
    t.color("foreground despues de agregar", Color.RED, b.getForeground());
    t.color("selectedForeground despues de agregar", Color.BLUE, a.getForeground());

    final float before = b.getFont().getSize2D();
    nav.fontSize(30);
    t.ok("fontSize cambia la letra de todos", b.getFont().getSize2D() > before && a.getFont().getSize2D() > before);

    nav.bold();
    t.ok("bold pone en negrita a todos", a.getFont().isBold() && b.getFont().isBold());
    nav.add(Nav.item("c", "C"));
    final JLabel c = label(nav, "C");
    t.ok("bold alcanza tambien a los que se agregan despues", c.getFont().isBold());
    t.ok("bold conserva el tamano de letra", c.getFont().getSize2D() == a.getFont().getSize2D());
  }

  /** Cada elemento se arma solo: icono, color y letra propios, sin depender del menu. */
  private static void entries(Checks t) {
    t.group("Nav: elementos sueltos");
    final javax.swing.ImageIcon icon = new javax.swing.ImageIcon();
    final Nav<String> nav = Nav.<String>vertical()
        .foreground(NORMAL).selectedForeground(SELECTED).hoverForeground(HOVER)
        .add(Nav.item("a", "A"))
        .add(Nav.item("b", "B").foreground(OWN).selectedForeground(Color.BLUE).bold().fontSize(30))
        .add(Nav.link("D", () -> { }).iconAfter(icon))
        .add(Nav.item("c", "C").icon(icon));
    nav.setSize(300, 300);
    layout(nav);
    final JLabel a = label(nav, "A");
    final JLabel b = label(nav, "B");
    final JLabel c = label(nav, "C");
    final JLabel d = label(nav, "D");

    t.color("un elemento con foreground propio lo usa", OWN, b.getForeground());
    t.color("los demas siguen con el del menu", NORMAL, a.getForeground());
    nav.setValue("b");
    t.color("selectedForeground propio", Color.BLUE, b.getForeground());
    nav.setValue("a");
    t.color("y el menu sigue con el suyo", SELECTED, a.getForeground());

    fire(b, MouseEvent.MOUSE_ENTERED, MouseEvent.NOBUTTON);
    t.ok("con mouse encima, uno con color propio aclara el suyo (no usa el hover del menu)",
        !b.getForeground().equals(HOVER) && !b.getForeground().equals(OWN));
    fire(b, MouseEvent.MOUSE_EXITED, MouseEvent.NOBUTTON);
    t.color("y al salir vuelve al propio", OWN, b.getForeground());

    t.ok("bold propio sin que el menu lo pida", b.getFont().isBold() && !a.getFont().isBold());
    t.ok("fontSize propio sin cambiar a los demas", b.getFont().getSize2D() > a.getFont().getSize2D());
    t.ok("iconAfter pone el icono", d.getIcon() != null);
    t.ok("iconAfter lo deja a la derecha del texto", d.getHorizontalTextPosition() == javax.swing.SwingConstants.LEFT);
    t.ok("icon normal lo deja a la izquierda", c.getIcon() != null && c.getHorizontalTextPosition() != javax.swing.SwingConstants.LEFT);

    // Un ajuste que llega despues de agregarlo tambien se ve.
    final NavItem<String> late = Nav.item("e", "E");
    nav.add(late);
    final JLabel e = label(nav, "E");
    t.color("el elemento parte con el color del menu", NORMAL, e.getForeground());
    late.foreground(Color.GREEN);
    t.color("foreground despues de agregarlo", Color.GREEN, e.getForeground());
    t.eq("getText()", "E", late.getText());

    t.eq("NavItem.value", "e", late.value);
    t.ok("un item sin pagina trae page null", late.page == null);

    t.noThrow("un elemento no puede estar en dos menus", () -> {
      try {
        Nav.<String>vertical().add(late);
        throw new AssertionError("debio fallar");
      } catch (IllegalStateException expected) {
        // bien
      }
    });

    t.noThrow("un valor nulo se rechaza", () -> {
      try {
        Nav.item(null, "X");
        throw new AssertionError("debio fallar");
      } catch (NullPointerException expected) {
        // bien
      }
    });
  }

  /** Vertical y horizontal se arman, se acomodan y aceptan glue y componentes propios. */
  private static void layouts(Checks t) {
    t.group("Nav: contenedor");
    t.noThrow("vertical con glue y un componente propio", () -> {
      final Nav<String> nav = Nav.<String>vertical().gap(6).padding(4)
          .add(Nav.item("a", "A")).glue().add(Nav.link("Salir", () -> { })).children(new JLabel("extra"));
      nav.setSize(200, 400);
      layout(nav);
    });
    t.noThrow("horizontal", () -> {
      final Nav<String> nav = Nav.<String>horizontal().add(Nav.item("a", "A")).add(Nav.item("b", "B")).glue()
          .add(Nav.link("Ayuda", () -> { }));
      nav.setSize(400, 40);
      layout(nav);
      t.ok("la fila reparte los elementos de izquierda a derecha",
          label(nav, "A").getX() < label(nav, "B").getX());
    });

    // add(JComponent): cualquier componente propio entra en su lugar de la cadena; Nav.separator() es una linea.
    final JLabel title = new JLabel("Titulo");
    final Nav<String> mixed = Nav.<String>vertical()
        .add(Nav.item("a", "A")).add(Nav.separator()).add(title).add(Nav.link("Ayuda", () -> { }));
    mixed.setSize(200, 300);
    layout(mixed);
    final Component separator = mixed.getComponent(1);
    t.ok("add(JComponent) agrega en el orden de la cadena",
        mixed.getComponent(2) == title && mixed.getComponentCount() == 4);
    t.ok("Nav.separator() es un Separator", separator instanceof tessera.kit.Separator);
    t.ok("el separador queda entre los elementos",
        label(mixed, "A").getY() < separator.getY() && separator.getY() < title.getY());
    t.ok("el separador ocupa todo el ancho de la columna", separator.getWidth() == mixed.getWidth());
    t.ok("el separador tiene el alto pedido (10 px escalados)",
        separator.getHeight() == tessera.theme.Metrics.px(10));
    t.noThrow("add(JComponent) rechaza null", () -> {
      try {
        Nav.<String>vertical().add((javax.swing.JComponent) null);
        throw new AssertionError("debio fallar");
      } catch (NullPointerException expected) {
        // bien
      }
    });

    final Nav<String> vertical = Nav.<String>vertical().add(Nav.item("a", "A")).add(Nav.item("b", "B"));
    vertical.setSize(200, 100);
    layout(vertical);
    t.ok("la columna apila de arriba hacia abajo", label(vertical, "A").getY() < label(vertical, "B").getY());
    t.ok("en columna cada elemento ocupa todo el ancho (todo el renglon es clicable)",
        label(vertical, "A").getWidth() == vertical.getWidth());
  }

  /** Con paginas, el menu tambien muestra el panel del elegido: no hace falta reemplazar paneles a mano. */
  private static void pages(Checks t) {
    t.group("Nav: paginas (content)");
    final javax.swing.JPanel one = new javax.swing.JPanel();
    final javax.swing.JPanel two = new javax.swing.JPanel();
    final List<NavItem<String>> shown = new ArrayList<>();
    final List<String> changes = new ArrayList<>();
    final Nav<String> nav = Nav.<String>vertical()
        .add(Nav.page("one", "Uno", one))
        .add(Nav.page("two", "Dos", two).tip("Segunda"))
        .add(Nav.item("none", "Sin pagina"))
        .add(Nav.link("Ayuda", () -> { }))
        .onShow(shown::add)
        .onChange(changes::add);
    nav.content().setSize(100, 100);
    layout(nav.content());

    t.ok("sin elegir, no se muestra ninguna pagina", shown.isEmpty());

    nav.setValue("two");
    t.ok("elegir muestra su pagina", two.isVisible() && !one.isVisible());
    t.ok("onShow recibe el elemento con su pagina y su valor",
        shown.size() == 1 && shown.get(0).page == two && "two".equals(shown.get(0).value));

    press(label(nav, "Uno"), MouseEvent.BUTTON1);
    t.ok("el clic cambia de pagina", one.isVisible() && !two.isVisible());
    t.eq("onChange sigue avisando", 2, changes.size());

    press(label(nav, "Uno"), MouseEvent.BUTTON1);
    t.eq("elegir de nuevo la elegida no avisa a onChange", 2, changes.size());
    t.eq("pero vuelve a mostrarla (onShow, para refrescar)", 3, shown.size());

    nav.setValue("one");
    t.eq("setValue con la elegida tambien la refresca", 4, shown.size());

    nav.setValue("none");
    t.ok("un item sin pagina deja la que se veia", one.isVisible());
    t.eq("y no corre onShow", 4, shown.size());

    press(label(nav, "Ayuda"), MouseEvent.BUTTON1);
    t.ok("un enlace no cambia la pagina", one.isVisible() && shown.size() == 4);

    t.ok("contains: valor que se elige", nav.contains("one") && nav.contains("none"));
    t.ok("contains: valor desconocido", !nav.contains("zzz"));
    t.ok("content() es siempre el mismo panel", nav.content() == nav.content() && one.getParent() == nav.content());

    t.noThrow("una pagina nula se rechaza", () -> {
      try {
        Nav.page("x", "X", null);
        throw new AssertionError("debio fallar");
      } catch (NullPointerException expected) {
        // bien
      }
    });
  }

  // ---------------------------------------------------------------------------------------- //

  private static void layout(Container c) {
    c.doLayout();
    for (Component child : c.getComponents()) {
      if (child instanceof Container) {
        layout((Container) child);
      }
    }
  }

  private static JLabel label(Container nav, String text) {
    for (Component child : nav.getComponents()) {
      if (child instanceof JLabel && text.equals(((JLabel) child).getText())) {
        return (JLabel) child;
      }
    }
    throw new IllegalStateException("no hay una etiqueta '" + text + "'");
  }

  private static void press(JLabel label, int button) {
    fire(label, MouseEvent.MOUSE_PRESSED, button);
  }

  private static void fire(JLabel label, int id, int button) {
    final MouseEvent event = new MouseEvent(label, id, System.currentTimeMillis(), 0, 1, 1, 1, false, button);
    for (java.awt.event.MouseListener listener : label.getMouseListeners()) {
      switch (id) {
        case MouseEvent.MOUSE_PRESSED: listener.mousePressed(event); break;
        case MouseEvent.MOUSE_ENTERED: listener.mouseEntered(event); break;
        case MouseEvent.MOUSE_EXITED: listener.mouseExited(event); break;
        default: break;
      }
    }
  }
}
