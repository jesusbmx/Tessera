package tessera.kit;

/**
 * Un elemento de un {@link Nav} que solo corre una accion al hacer clic (ayuda, comprar, acerca de): nunca queda
 * elegido, no tiene valor ni pagina y no avisa a {@code onChange}.
 *
 * <pre>
 * Nav.link("Centro de ayuda", () -&gt; openUrl(HELP_URL)).iconAfter("app/img/link.svg", 18)
 * </pre>
 */
public final class NavLink extends NavEntry<NavLink> {

  final Runnable action;

  NavLink(String text, Runnable action) {
    super(text);
    this.action = action;
  }
}
