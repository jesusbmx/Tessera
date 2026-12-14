package tessera.kit;

import java.awt.Color;
import java.awt.Cursor;
import javax.swing.Icon;
import javax.swing.SwingConstants;
import tessera.theme.Icons;

/**
 * Lo que tienen en comun los elementos de un {@link Nav}: el texto, la ayuda, el icono y, si hace falta, su propia
 * letra y colores. Se crea con {@link Nav#item}, {@link Nav#page} o {@link Nav#link} y se agrega con
 * {@link Nav#add(NavItem)} / {@link Nav#add(NavLink)}; cada elemento se configura <b>solo</b>, sin depender del menu:
 *
 * <pre>
 * Nav.link("Centro de ayuda", this::openHelp).iconAfter("app/img/link.svg", 18).foreground(Color.GRAY)
 * </pre>
 *
 * Lo que no se pida aqui lo decide el menu (su tamano de letra y sus colores). Un elemento vive en un solo menu.
 *
 * @param <E> el tipo concreto del elemento, para que la cadena siga devolviendolo
 */
public abstract class NavEntry<E extends NavEntry<E>> {

  /** El texto que se ve; el menu lo agrega a su panel y le conecta el mouse. */
  final Label label;

  // null / 0 = lo que diga el menu
  Color foreground;
  Color selectedForeground;
  boolean bold;
  int fontSize;

  private Nav<?> owner;

  NavEntry(String text) {
    label = Label.text(text);
    label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
  }

  @SuppressWarnings("unchecked")
  private E self() {
    return (E) this;
  }

  /** El texto del elemento. */
  public String getText() {
    return label.getText();
  }

  /** Ayuda breve que sale al dejar el mouse encima. */
  public E tip(String tip) {
    label.tip(tip);
    return self();
  }

  /** Icono desde un recurso del classpath (SVG o imagen) a ese tamano, a la izquierda del texto. */
  public E icon(String resource, int size) {
    return icon(Icons.of(resource, size));
  }

  public E icon(Icon icon) {
    label.setIcon(icon);
    label.setHorizontalTextPosition(SwingConstants.TRAILING);
    return self();
  }

  /** Icono a la derecha del texto (el de un enlace que sale de la app). */
  public E iconAfter(String resource, int size) {
    return iconAfter(Icons.of(resource, size));
  }

  public E iconAfter(Icon icon) {
    label.setIcon(icon);
    label.setHorizontalTextPosition(SwingConstants.LEFT);
    return self();
  }

  /** Color del texto de este elemento (por omision el del menu). Con el mouse encima toma el mismo, mas claro. */
  public E foreground(Color color) {
    foreground = color;
    changed();
    return self();
  }

  /** Color de este elemento cuando esta elegido (por omision el del menu). */
  public E selectedForeground(Color color) {
    selectedForeground = color;
    changed();
    return self();
  }

  /** Letra en negrita en este elemento, aunque el menu no la use. */
  public E bold() {
    bold = true;
    changed();
    return self();
  }

  /** Tamano de la letra (puntos, escalado con la interfaz) de este elemento (por omision el del menu). */
  public E fontSize(int size) {
    fontSize = size;
    changed();
    return self();
  }

  /** El menu lo recibe: un elemento no puede estar en dos menus a la vez. */
  void attach(Nav<?> nav) {
    if (owner != null) {
      throw new IllegalStateException("'" + getText() + "' ya esta en un menu: crea un elemento nuevo para cada Nav");
    }
    owner = nav;
  }

  /** Un ajuste cambio despues de agregar el elemento: el menu lo vuelve a pintar. */
  private void changed() {
    if (owner != null) {
      owner.style(this);
    }
  }
}
