package tessera.kit;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.Icon;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import tessera.theme.Icons;
import tessera.theme.Metrics;
import tessera.theme.Theme;

/**
 * Menu de navegacion: una columna (o fila) de textos donde uno esta <b>elegido</b> (el que se ve en pantalla)
 * y otros solo hacen algo al hacer clic (ayuda, comprar, acerca de). Reemplaza al menu lateral armado a mano
 * con etiquetas, colores y un {@code switch} para saber cual esta seleccionado.
 *
 * <pre>
 * Nav&lt;Screen&gt; nav = Nav.&lt;Screen&gt;vertical()
 *     .item(Screen.HOME, "Inicio")                          // se elige: cambia de pantalla
 *     .item(Screen.CLIENTS, "Clientes", "Lista de clientes")  // con ayuda (tooltip)
 *     .link("Ayuda", this::openHelp)                       // solo corre la accion, nunca queda elegido
 *     .onChange(screen -&gt; pages.show(screen.name()));
 * nav.setValue(Screen.HOME);                                // elige por codigo (tambien dispara onChange)
 * </pre>
 *
 * Para una ventana con menu y contenido, cada elemento puede traer su pagina y el menu se encarga de mostrarla
 * (no hay que reemplazar paneles a mano):
 *
 * <pre>
 * Nav&lt;String&gt; nav = Nav.&lt;String&gt;vertical()
 *     .page("home", "Inicio", new HomePanel())
 *     .page("clients", "Clientes", new ClientsPanel())
 *     .onShow(page -&gt; ((Refreshable) page).refresh());      // cada vez que se muestra una pagina
 * frame.add(Page.create().left(nav).center(nav.content()));
 * nav.setValue("home");
 * </pre>
 *
 * La barra sola cuida los colores (normal, al pasar el mouse y elegido) y el cursor de mano: no hay etiquetas
 * que crear ni que mantener en sincronia. Sobre un fondo oscuro (el banner del tema) se cambia el color del texto:
 * {@code .foreground(Theme.palette().onBanner)}.
 *
 * @param <T> tipo del valor de cada elemento (un enum con las pantallas, un texto, un entero)
 */
public class Nav<T> extends Box<Nav<T>> {

  /** Un elemento: un texto con su valor (si se elige) o su accion (si es un enlace). */
  private final class Entry {
    final T value;
    final Runnable action;
    final Component page;   // lo que se muestra en content() al elegirlo; null si no tiene
    final String card;      // nombre de esa pagina dentro de content()
    final Label label;

    /** @param action {@code null} si el elemento se elige; la accion si es un enlace. */
    Entry(T value, Runnable action, String text, String tip, Component page) {
      this.value = value;
      this.action = action;
      this.page = page;
      this.card = String.valueOf(pages.getComponentCount());
      this.label = Label.text(text).tip(tip);
      label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
      label.addMouseListener(new MouseAdapter() {
        @Override
        public void mouseEntered(MouseEvent e) {
          hover = Entry.this;
          paint(Entry.this);
        }

        @Override
        public void mouseExited(MouseEvent e) {
          hover = null;
          paint(Entry.this);
        }

        @Override
        public void mousePressed(MouseEvent e) {
          if (!SwingUtilities.isLeftMouseButton(e)) {
            return;
          }
          if (action != null) {
            action.run();
          } else {
            choose(Entry.this);
          }
        }
      });
    }
  }

  private final boolean vertical;
  private final List<Entry> entries = new ArrayList<>();
  private final List<Consumer<T>> listeners = new ArrayList<>();
  private final List<Consumer<Component>> showListeners = new ArrayList<>();
  private final Pages pages = Pages.create();
  private final Insets itemPadding = new Insets(4, 12, 4, 12);
  private Entry selected;
  private Entry hover;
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

  /** Agrega un elemento que se elige: su valor y el texto. */
  public Nav<T> item(T value, String text) {
    return item(value, text, null);
  }

  /** Agrega un elemento que se elige, con una ayuda breve que sale al dejar el mouse encima. */
  public Nav<T> item(T value, String text, String tip) {
    return add(new Entry(Objects.requireNonNull(value, "value"), null, text, tip, null));
  }

  /** Agrega un elemento que se elige y que muestra esta pagina (un panel) en {@link #content()} al elegirlo. */
  public Nav<T> page(T value, String text, Component page) {
    return page(value, text, null, page);
  }

  /** Lo mismo, con una ayuda breve que sale al dejar el mouse encima. */
  public Nav<T> page(T value, String text, String tip, Component page) {
    final Entry entry = new Entry(Objects.requireNonNull(value, "value"), null, text, tip,
        Objects.requireNonNull(page, "page"));
    pages.page(entry.card, page);
    return add(entry);
  }

  /**
   * El lugar donde se ve la pagina del elemento elegido (una a la vez): se pone en la ventana, junto al menu.
   * Los elementos agregados con {@link #item} no tienen pagina y no cambian lo que se ve.
   */
  public Pages content() {
    return pages;
  }

  /** Agrega un enlace: al hacer clic corre la accion y no cambia lo elegido (ayuda, comprar, acerca de). */
  public Nav<T> link(String text, Runnable action) {
    return link(text, null, action);
  }

  /** Agrega un enlace con una ayuda breve que sale al dejar el mouse encima. */
  public Nav<T> link(String text, String tip, Runnable action) {
    return add(new Entry(null, Objects.requireNonNull(action, "action"), text, tip, null));
  }

  /** Icono del <b>ultimo</b> elemento agregado, desde un recurso del classpath (SVG o imagen) a ese tamano. */
  public Nav<T> icon(String resource, int size) {
    return icon(Icons.of(resource, size));
  }

  /** Icono del <b>ultimo</b> elemento agregado, a la izquierda del texto. */
  public Nav<T> icon(Icon icon) {
    last("icon()").label.setIcon(icon);
    return this;
  }

  /** Icono del <b>ultimo</b> elemento agregado, a la derecha del texto (el de un enlace que sale de la app). */
  public Nav<T> iconAfter(String resource, int size) {
    return iconAfter(Icons.of(resource, size));
  }

  public Nav<T> iconAfter(Icon icon) {
    final Label label = last("iconAfter()").label;
    label.setIcon(icon);
    label.setHorizontalTextPosition(SwingConstants.LEFT);
    return this;
  }

  private Entry last(String method) {
    if (entries.isEmpty()) {
      throw new IllegalStateException(method + " va despues de item() o link()");
    }
    return entries.get(entries.size() - 1);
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

  private Nav<T> add(Entry entry) {
    entries.add(entry);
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
   * Que hacer cada vez que se muestra una pagina (con la pagina), tambien al elegir de nuevo la que ya estaba
   * elegida: sirve para refrescar sus datos. {@code onChange}, en cambio, solo avisa cuando cambia lo elegido.
   */
  public Nav<T> onShow(Consumer<Component> action) {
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
    final Entry entry = find(value);
    if (entry != null) {
      choose(entry);
    }
  }

  private Entry find(T value) {
    for (Entry entry : entries) {
      if (entry.action == null && Objects.equals(entry.value, value)) {
        return entry;
      }
    }
    return null;
  }

  private void choose(Entry entry) {
    final boolean changed = entry != selected;
    if (changed) {
      final Entry previous = selected;
      selected = entry;
      if (previous != null) {
        paint(previous);
      }
      if (entry != null) {
        paint(entry);
      }
    }

    if (entry != null && entry.page != null) {
      pages.show(entry.card);
      for (Consumer<Component> listener : new ArrayList<>(showListeners)) {
        listener.accept(entry.page);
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

  /** Letra, margen y color de un elemento. */
  private void style(Entry entry) {
    if (bold) {
      entry.label.bold();
    }
    if (fontSize > 0) {
      entry.label.fontSize(fontSize);
    }
    entry.label.padding(itemPadding.top, itemPadding.left, itemPadding.bottom, itemPadding.right);
    paint(entry);
  }

  private void restyle() {
    for (Entry entry : entries) {
      style(entry);
    }
  }

  private void paint(Entry entry) {
    final boolean isSelected = entry == selected;
    final boolean isHover = entry == hover;
    final Color color;
    if (isSelected) {
      color = isHover ? hoverSelectedColor() : selectedColor();
    } else {
      color = isHover ? hoverColor() : normalColor();
    }
    entry.label.setForeground(color);
  }

  private Color normalColor() {
    if (foreground != null) {
      return foreground;
    }
    final Color text = UIManager.getColor("Label.foreground");
    return text != null ? text : Color.BLACK;
  }

  private Color selectedColor() {
    return selectedForeground != null ? selectedForeground : Theme.accent();
  }

  private Color hoverColor() {
    return hoverForeground != null ? hoverForeground : lighter(normalColor());
  }

  private Color hoverSelectedColor() {
    return hoverSelectedForeground != null ? hoverSelectedForeground : lighter(selectedColor());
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
