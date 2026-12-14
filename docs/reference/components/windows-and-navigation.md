# Ventanas (`tessera.components`)

Mover ventanas sin decoracion.

[← Componentes sueltos](README.md)

> El menu de navegacion (lo que antes era `InteractiveNavbar`) ahora es [`Nav`](../kit/containers/nav.md), un contenedor del kit.

## `WindowDragListener`

Mueve una **ventana sin decoracion** arrastrando un componente (tu propia barra de titulo).

```java
final JFrame frame = new JFrame();
frame.setUndecorated(true);
new WindowDragListener(frame).setup(titleBar);               // al arrastrar titleBar se mueve la ventana
```
