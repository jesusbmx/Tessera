package tessera.test;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import tessera.kit.Nav;
import tessera.theme.Theme;

/** {@link Nav}: elegir por clic y por codigo, enlaces que no eligen, avisos y colores (normal, elegido, mouse encima). */
final class NavTests {

  private enum Screen { HOME, CLIENTS, REPORTS }

  private static final Color NORMAL = new Color(0xE0, 0xE0, 0xE0);
  private static final Color SELECTED = new Color(0x18, 0xC6, 0x9C);
  private static final Color HOVER = new Color(0xFF, 0xFF, 0xFF);

  private NavTests() {
  }

  static void run(Checks t) {
    t.group("Nav: elegir, enlaces y avisos");
    Theme.light().install();

    final List<Screen> changes = new ArrayList<>();
    final List<String> links = new ArrayList<>();
    final Nav<Screen> nav = Nav.<Screen>vertical()
        .foreground(NORMAL).selectedForeground(SELECTED).hoverForeground(HOVER)
        .item(Screen.HOME, "Inicio")
        .item(Screen.CLIENTS, "Clientes", "Lista de clientes")
        .item(Screen.REPORTS, "Reportes")
        .link("Ayuda", "Abre la ayuda", () -> links.add("ayuda"))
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
    final Nav<String> other = Nav.<String>vertical().item("a", "A");
    other.setValue("z");
    t.ok("un valor que no existe se ignora", !other.hasValue());

    hover(t, nav);
    colors(t);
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

  /** Cambiar un color o la letra despues de agregar los elementos tambien los alcanza. */
  private static void colors(Checks t) {
    t.group("Nav: ajustes despues de agregar elementos");
    final Nav<String> nav = Nav.<String>vertical().item("a", "A").item("b", "B");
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
    nav.item("c", "C");
    final JLabel c = label(nav, "C");
    t.ok("bold alcanza tambien a los que se agregan despues", c.getFont().isBold());
    t.ok("bold conserva el tamano de letra", c.getFont().getSize2D() == a.getFont().getSize2D());

    nav.link("D", () -> { });
    nav.iconAfter(new javax.swing.ImageIcon());
    final JLabel d = label(nav, "D");
    t.ok("iconAfter pone el icono", d.getIcon() != null);
    t.ok("iconAfter lo deja a la derecha del texto", d.getHorizontalTextPosition() == javax.swing.SwingConstants.LEFT);
    t.ok("icon normal lo deja a la izquierda", label(nav, "C").getHorizontalTextPosition() != javax.swing.SwingConstants.LEFT);

    t.noThrow("iconAfter() sin elementos avisa con una excepcion clara", () -> {
      try {
        Nav.<String>vertical().iconAfter(new javax.swing.ImageIcon());
        throw new AssertionError("debio fallar");
      } catch (IllegalStateException expected) {
        // bien
      }
    });

    t.noThrow("icon() sin elementos avisa con una excepcion clara", () -> {
      try {
        Nav.<String>vertical().icon(new javax.swing.ImageIcon());
        throw new AssertionError("debio fallar");
      } catch (IllegalStateException expected) {
        // bien
      }
    });
  }

  /** Vertical y horizontal se arman, se acomodan y aceptan glue y componentes propios. */
  private static void layouts(Checks t) {
    t.group("Nav: contenedor");
    t.noThrow("vertical con glue y un componente propio", () -> {
      final Nav<String> nav = Nav.<String>vertical().gap(6).padding(4)
          .item("a", "A").glue().link("Salir", () -> { }).children(new JLabel("extra"));
      nav.setSize(200, 400);
      layout(nav);
    });
    t.noThrow("horizontal", () -> {
      final Nav<String> nav = Nav.<String>horizontal().item("a", "A").item("b", "B").glue().link("Ayuda", () -> { });
      nav.setSize(400, 40);
      layout(nav);
      t.ok("la fila reparte los elementos de izquierda a derecha",
          label(nav, "A").getX() < label(nav, "B").getX());
    });

    final Nav<String> vertical = Nav.<String>vertical().item("a", "A").item("b", "B");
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
    final List<Component> shown = new ArrayList<>();
    final List<String> changes = new ArrayList<>();
    final Nav<String> nav = Nav.<String>vertical()
        .page("one", "Uno", one)
        .page("two", "Dos", "Segunda", two)
        .item("none", "Sin pagina")
        .link("Ayuda", () -> { })
        .onShow(shown::add)
        .onChange(changes::add);
    nav.content().setSize(100, 100);
    layout(nav.content());

    t.ok("sin elegir, no se muestra ninguna pagina", shown.isEmpty());

    nav.setValue("two");
    t.ok("elegir muestra su pagina", two.isVisible() && !one.isVisible());
    t.ok("onShow recibe la pagina", shown.size() == 1 && shown.get(0) == two);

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
