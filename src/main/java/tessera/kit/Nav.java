package tessera.kit;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import tessera.theme.Metrics;
import tessera.theme.Theme;

/**
 * Menu de navegacion: una columna (o fila) de textos donde uno esta <b>elegido</b> (el que se ve en pantalla)
 * y otros solo hacen algo al hacer clic (ayuda, comprar, acerca de). Reemplaza al menu lateral armado a mano
 * con etiquetas, colores y un {@code switch} para saber cual esta seleccionado.
 *
 * <p>Cada elemento es un objeto <b>suelto</b> que se crea con {@link #item}, {@link #page} o {@link #link}, se
 * configura solo (ayuda, icono, color propio) y se agrega con {@link #add(NavItem)} / {@link #add(NavLink)}:
 *
 * <pre>
 * Nav&lt;Screen&gt; nav = Nav.&lt;Screen&gt;vertical()
 *     .add(Nav.item(Screen.HOME, "Inicio"))                                  // se elige: cambia de pantalla
 *     .add(Nav.item(Screen.CLIENTS, "Clientes").tip("Lista de clientes"))     // con ayuda (tooltip)
 *     .add(Nav.link("Ayuda", this::openHelp))                                // solo corre la accion, nunca queda elegido
 *     .onChange(screen -&gt; pages.show(screen.name()));
 * nav.setValue(Screen.HOME);                                                  // elige por codigo (tambien dispara onChange)
 * </pre>
 *
 * Para una ventana con menu y contenido, cada elemento puede traer su pagina y el menu se encarga de mostrarla
 * (no hay que reemplazar paneles a mano):
 *
 * <pre>
 * Nav&lt;String&gt; nav = Nav.&lt;String&gt;vertical()
 *     .add(Nav.page("home", "Inicio", new HomePanel()))
 *     .add(Nav.page("clients", "Clientes", new ClientsPanel()))
 *     .add(Nav.separator())                                                  // una linea entre los grupos
 *     .add(Nav.link("Ayuda", this::openHelp).iconAfter("app/img/link.svg", 18))
 *     .onShow(entry -&gt; ((Refreshable) entry.page).refresh());           // cada vez que se muestra una pagina
 * frame.add(Page.create().left(nav).center(nav.content()));
 * nav.setValue("home");
 * </pre>
 *
 * La barra sola cuida los colores (normal, al pasar el mouse y elegido) y el cursor de mano: no hay etiquetas
 * que crear ni que mantener en sincronia. Sobre un fondo oscuro (el banner del tema) se cambia el color del texto:
 * {@code .foreground(Theme.palette().onBanner)}. La letra y los colores de la barra valen para todos sus elementos;
 * un elemento puede traer los suyos ({@link NavEntry#foreground}, {@link NavEntry#fontSize}...).
 *
 * @param <T> tipo del valor de cada elemento (un enum con las pantallas, un texto, un entero)
 */
public class Nav<T> extends Box<Nav<T>> {

  /** Gris con transparencia: aclara un fondo oscuro y oscurece uno claro, sin depender del tema. */
  private static final Color SEPARATOR = new Color(128, 128, 128, 110);

  private final boolean vertical;
  private final List<NavEntry<?>> entries = new ArrayList<>();
  private final List<NavItem<T>> items = new ArrayList<>();
  private final List<Consumer<T>> listeners = new ArrayList<>();
  private final List<Consumer<NavItem<T>>> showListeners = new ArrayList<>();
  private final Pages pages = Pages.create();
  private final Insets itemPadding = new Insets(4, 12, 4, 12);
  private NavItem<T> selected;
  private NavEntry<?> hover;
  private int fontSize;
  private boolean bold;

  // null = el color del tema (se lee al pintar, asi sigue al tema instalado)
  private Color foreground;
  private Color selectedForeground;
  private Color hoverForeground;
  private Color hoverSelectedForeground;

  protected Nav(boolean vertical, int gap) {
    super(gap);
    this.vertical = vertical;
    relayout();
  }

  /** Menu en columna (un menu lateral), con 4 px entre elementos. Se escribe {@code Nav.<Tipo>vertical()}. */
  public static <T> Nav<T> vertical() {
    return new Nav<>(true, 4);
  }

  /** Menu en fila (una barra de arriba), con 4 px entre elementos. Se escribe {@code Nav.<Tipo>horizontal()}. */
  public static <T> Nav<T> horizontal() {
    return new Nav<>(false, 4);
  }

  // ------------------------------------------------------------------------ //
  //   E L E M E N T O S
  // ------------------------------------------------------------------------ //

  /** Un elemento que se elige: su valor y el texto. Se agrega con {@link #add(NavItem)}. */
  public static <V> NavItem<V> item(V value, String text) {
    return new NavItem<>(Objects.requireNonNull(value, "value"), text, null);
  }

  /**
   * Un elemento que se elige y que muestra esta pagina (un panel) en {@link #content()} al elegirlo. Se agrega con
   * {@link #add(NavItem)}.
   */
  public static <V> NavItem<V> page(V value, String text, Component page) {
    return new NavItem<>(Objects.requireNonNull(value, "value"), text, Objects.requireNonNull(page, "page"));
  }

  /** Un enlace: al hacer clic corre la accion y no cambia lo elegido (ayuda, comprar, acerca de). Se agrega con {@link #add(NavLink)}. */
  public static NavLink link(String text, Runnable action) {
    return new NavLink(text, Objects.requireNonNull(action, "action"));
  }

  /** Agrega un elemento que se elige (con o sin pagina). Un elemento solo puede estar en un menu. */
  public Nav<T> add(NavItem<T> item) {
    Objects.requireNonNull(item, "item");
    insert(item, () -> choose(item));
    items.add(item);
    if (item.page != null) {
      item.card = String.valueOf(pages.getComponentCount());
      pages.page(item.card, item.page);
    }
    return this;
  }

  /** Agrega un enlace. Un elemento solo puede estar en un menu. */
  public Nav<T> add(NavLink link) {
    Objects.requireNonNull(link, "link");
    return insert(link, link.action);
  }

  /**
   * Agrega un componente propio (un separador, un titulo) en su lugar de la cadena, entre los elementos. Es lo mismo
   * que {@code children(c)}, pero se escribe igual que los demas: {@code .add(Nav.separator())}. No se elige ni
   * hace nada; el menu solo lo acomoda (a todo el ancho en una columna).
   */
  public Nav<T> add(JComponent component) {
    return children(Objects.requireNonNull(component, "component"));
  }

  /**
   * Una linea fina que separa grupos de elementos (las vistas de los enlaces, por ejemplo): {@code .add(Nav.separator())}.
   * De 10 px de alto contando el aire de arriba y de abajo, en un gris translucido que se ve igual de bien sobre fondo
   * claro y sobre el banner oscuro. Para otro color o altura, el mismo {@link Separator}: {@code Nav.separator().color(c).height(px)}.
   * Es una linea horizontal (para una columna); en una fila va un {@code Separator.vertical()}.
   */
  public static Separator separator() {
    return Separator.horizontal().color(SEPARATOR).height(10);
  }

  /**
   * El lugar donde se ve la pagina del elemento elegido (una a la vez): se pone en la ventana, junto al menu.
   * Los elementos sin pagina ({@link #item}) no cambian lo que se ve.
   */
  public Pages content() {
    return pages;
  }

  /** Deja un hueco elastico: lo que se agregue despues queda pegado al final (abajo, o a la derecha). */
  public Nav<T> glue() {
    final JPanel spacer = new JPanel();
    spacer.setOpaque(false);
    spacer.setPreferredSize(new Dimension(0, 0));
    spacer.setMinimumSize(new Dimension(0, 0));
    put(spacer, vertical ? "growy, pushy" : "growx, pushx");
    return this;
  }

  /** Pone el texto del elemento en el menu y lo conecta al mouse: {@code press} corre con el clic izquierdo. */
  private Nav<T> insert(NavEntry<?> entry, Runnable press) {
    entry.attach(this);
    entries.add(entry);
    entry.label.addMouseListener(new MouseAdapter() {
      @Override
      public void mouseEntered(MouseEvent e) {
        hover = entry;
        paint(entry);
      }

      @Override
      public void mouseExited(MouseEvent e) {
        hover = null;
        paint(entry);
      }

      @Override
      public void mousePressed(MouseEvent e) {
        if (SwingUtilities.isLeftMouseButton(e)) {
          press.run();
        }
      }
    });
    style(entry);
    put(entry.label, vertical ? "growx" : "");
    return this;
  }

  // ------------------------------------------------------------------------ //
  //   C O N F I G U R A C I O N
  // ------------------------------------------------------------------------ //

  /** Espacio (px) entre un elemento y el siguiente. */
  public Nav<T> gap(int gap) {
    setGap(gap);
    return this;
  }

  /** Tamano de la letra (en puntos, escalado con la interfaz) de todos los elementos, los de antes y los de despues. */
  @Override
  public Nav<T> fontSize(int size) {
    fontSize = size;
    restyle();
    return this;
  }

  /** Letra en negrita en todos los elementos, los de antes y los de despues. */
  @Override
  public Nav<T> bold() {
    bold = true;
    restyle();
    return this;
  }

  /** Margen (px) alrededor del texto de cada elemento: arriba, izquierda, abajo y derecha (por omision 4, 12, 4, 12). */
  public Nav<T> itemPadding(int top, int left, int bottom, int right) {
    itemPadding.set(top, left, bottom, right);
    restyle();
    return this;
  }

  /** Color del texto de los elementos (por omision el del tema; sobre el banner oscuro, {@code Theme.palette().onBanner}). */
  public Nav<T> foreground(Color color) {
    foreground = color;
    restyle();
    return this;
  }

  /** Color del elemento elegido (por omision el acento del tema). */
  public Nav<T> selectedForeground(Color color) {
    selectedForeground = color;
    restyle();
    return this;
  }

  /** Color al pasar el mouse sobre un elemento (por omision el normal, mas claro). */
  public Nav<T> hoverForeground(Color color) {
    hoverForeground = color;
    restyle();
    return this;
  }

  /** Color al pasar el mouse sobre el elemento elegido (por omision el del elegido, mas claro). */
  public Nav<T> hoverSelectedForeground(Color color) {
    hoverSelectedForeground = color;
    restyle();
    return this;
  }

  /** Que hacer cada vez que cambia el elemento elegido (tambien si se elige por codigo), con su valor. */
  public Nav<T> onChange(Consumer<T> action) {
    listeners.add(action);
    return this;
  }

  public Nav<T> onChange(Runnable action) {
    return onChange(value -> action.run());
  }

  /**
   * Que hacer cada vez que se muestra una pagina (con su elemento: {@code entry.page}), tambien al elegir de nuevo
   * la que ya estaba elegida: sirve para refrescar sus datos. {@code onChange}, en cambio, solo avisa cuando cambia
   * lo elegido.
   */
  public Nav<T> onShow(Consumer<NavItem<T>> action) {
    showListeners.add(action);
    return this;
  }

  // ------------------------------------------------------------------------ //
  //   V A L O R
  // ------------------------------------------------------------------------ //

  /** Valor del elemento elegido, o {@code null} si no hay ninguno. */
  public T getValue() {
    return selected == null ? null : selected.value;
  }

  /** Valor del elemento elegido, o {@code defaultValue} si no hay ninguno. */
  public T getValue(T defaultValue) {
    return selected == null ? defaultValue : selected.value;
  }

  /** Hay un elemento elegido. */
  public boolean hasValue() {
    return selected != null;
  }

  /** El elemento elegido es ese. */
  public boolean is(T value) {
    return selected != null && Objects.equals(selected.value, value);
  }

  /** Hay un elemento que se elige con ese valor (sirve para validar un valor que viene de fuera, como un enlace de la app). */
  public boolean contains(T value) {
    return find(value) != null;
  }

  /**
   * Elige el elemento con ese valor: muestra su pagina (si tiene) y avisa a los {@link #onChange} si cambio. Si ya
   * estaba elegido solo vuelve a mostrar su pagina (y corre {@link #onShow}). {@code null} deja la barra sin
   * eleccion; un valor que no esta entre los elementos se ignora.
   */
  public void setValue(T value) {
    if (value == null) {
      choose(null);
      return;
    }
    final NavItem<T> item = find(value);
    if (item != null) {
      choose(item);
    }
  }

  private NavItem<T> find(T value) {
    for (NavItem<T> item : items) {
      if (Objects.equals(item.value, value)) {
        return item;
      }
    }
    return null;
  }

  private void choose(NavItem<T> item) {
    final boolean changed = item != selected;
    if (changed) {
      final NavItem<T> previous = selected;
      selected = item;
      if (previous != null) {
        paint(previous);
      }
      if (item != null) {
        paint(item);
      }
    }

    if (item != null && item.page != null) {
      pages.show(item.card);
      for (Consumer<NavItem<T>> listener : new ArrayList<>(showListeners)) {
        listener.accept(item);
      }
    }

    if (changed) {
      final T value = getValue();
      for (Consumer<T> listener : new ArrayList<>(listeners)) {
        listener.accept(value);
      }
    }
  }

  // ------------------------------------------------------------------------ //
  //   A S P E C T O
  // ------------------------------------------------------------------------ //

  /** Letra, margen y color de un elemento: lo del menu, salvo lo que el elemento pida distinto. */
  void style(NavEntry<?> entry) {
    if (bold || entry.bold) {
      entry.label.bold();
    }
    final int size = entry.fontSize > 0 ? entry.fontSize : fontSize;
    if (size > 0) {
      entry.label.fontSize(size);
    }
    entry.label.padding(itemPadding.top, itemPadding.left, itemPadding.bottom, itemPadding.right);
    paint(entry);
  }

  private void restyle() {
    for (NavEntry<?> entry : entries) {
      style(entry);
    }
  }

  private void paint(NavEntry<?> entry) {
    final boolean isSelected = entry == selected;
    final boolean isHover = entry == hover;
    final Color color;
    if (isSelected) {
      color = isHover ? hoverSelectedColor(entry) : selectedColor(entry);
    } else {
      color = isHover ? hoverColor(entry) : normalColor(entry);
    }
    entry.label.setForeground(color);
  }

  private Color normalColor(NavEntry<?> entry) {
    if (entry.foreground != null) {
      return entry.foreground;
    }
    if (foreground != null) {
      return foreground;
    }
    final Color text = UIManager.getColor("Label.foreground");
    return text != null ? text : Color.BLACK;
  }

  private Color selectedColor(NavEntry<?> entry) {
    if (entry.selectedForeground != null) {
      return entry.selectedForeground;
    }
    return selectedForeground != null ? selectedForeground : Theme.accent();
  }

  // El color de hover de la barra vale para los elementos que no traen su propio color; si traen uno, lo aclara.
  private Color hoverColor(NavEntry<?> entry) {
    if (entry.foreground == null && hoverForeground != null) {
      return hoverForeground;
    }
    return lighter(normalColor(entry));
  }

  private Color hoverSelectedColor(NavEntry<?> entry) {
    if (entry.selectedForeground == null && hoverSelectedForeground != null) {
      return hoverSelectedForeground;
    }
    return lighter(selectedColor(entry));
  }

  /** El mismo color con 1.5 veces mas brillo (sin pasar del maximo). */
  private static Color lighter(Color color) {
    final float[] hsb = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
    hsb[2] = Math.min(1.0f, hsb[2] * 1.5f);
    return new Color(Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]));
  }

  // ------------------------------------------------------------------------ //
  //   C O N T E N E D O R
  // ------------------------------------------------------------------------ //

  @Override
  protected String migLayout() {
    final String gap = Metrics.px(gap()) + "px";
    return vertical
        ? migInsets() + ", wrap 1, gapy " + gap + ", hidemode 3, novisualpadding"
        : migInsets() + ", gap " + gap + " 0, hidemode 3, novisualpadding";
  }

  @Override
  protected String columns() {
    return vertical ? "[grow]" : "";
  }

  @Override
  protected String rows() {
    return vertical ? "" : "[center]";
  }

  /** Un componente propio (un separador, un titulo) que se agrega con {@code children(...)}. */
  @Override
  protected void place(Component child) {
    put(child, vertical ? "growx" : "");
  }
}
