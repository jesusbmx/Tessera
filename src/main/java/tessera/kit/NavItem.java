package tessera.kit;

import java.awt.Component;

/**
 * Un elemento de un {@link Nav} que se <b>elige</b>: tiene un valor y, si se creo con {@link Nav#page}, su pagina
 * (el panel que el menu muestra al elegirlo).
 *
 * <pre>
 * Nav.page("clients", "Clientes", new ClientsPanel()).tip("Lista de clientes")
 * </pre>
 *
 * @param <T> tipo del valor (un enum con las pantallas, un texto, un entero)
 */
public final class NavItem<T> extends NavEntry<NavItem<T>> {

  /** Lo que identifica al elemento: lo que devuelve {@code nav.getValue()} cuando esta elegido. */
  public final T value;

  /** El panel que se muestra al elegirlo, o {@code null} si el elemento no tiene pagina. */
  public final Component page;

  /** Nombre de la pagina dentro de {@code Nav.content()}; lo pone el menu al agregarla. */
  String card;

  NavItem(T value, String text, Component page) {
    super(text);
    this.value = value;
    this.page = page;
  }
}
