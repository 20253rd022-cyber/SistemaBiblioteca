import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

// ──────────────────────────────────────────────────────────────
// ENUMERADORES
// ──────────────────────────────────────────────────────────────
enum EstadoPrestamo {
    ACTIVO,
    VENCIDO,
    DEVUELTO,
    CANCELADO
}

enum EstadoEjemplar {
    DISPONIBLE,
    PRESTADO,
    RESERVADO,
    DAÑADO,
    BAJA
}

// ──────────────────────────────────────────────────────────────
// CLASES
// ──────────────────────────────────────────────────────────────
class Ejemplar {
    private int idEjemplar;
    private EstadoEjemplar estado;

    public Ejemplar(int idEjemplar) {
        this.idEjemplar = idEjemplar;
        this.estado = EstadoEjemplar.DISPONIBLE;
    }

    public int getIdEjemplar() {
        return idEjemplar;
    }

    public EstadoEjemplar getEstado() {
        return estado;
    }

    public void marcarPrestado() {
        this.estado = EstadoEjemplar.PRESTADO;
    }

    public void marcarDisponible() {
        this.estado = EstadoEjemplar.DISPONIBLE;
    }
}

class Libro {
    private String isbn;
    private String titulo;
    private boolean disponible;
    private List<Ejemplar> ejemplares;

    public Libro(String isbn, String titulo) {
        this.isbn = isbn;
        this.titulo = titulo;
        this.ejemplares = new ArrayList<>();
        this.disponible = true;
    }

    public void agregarEjemplar(Ejemplar e) {
        ejemplares.add(e);
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitulo() {
        return titulo;
    }

    public List<Ejemplar> getEjemplares() {
        return ejemplares;
    }

    public boolean estaDisponible() {
        for (Ejemplar e : ejemplares) {
            if (e.getEstado() == EstadoEjemplar.DISPONIBLE) {
                return true;
            }
        }
        return false;
    }

    public void marcarPrestado() {
        this.disponible = false;
    }

    public void marcarDisponible() {
        this.disponible = estaDisponible();
    }
}

class Prestamo {
    private int idPrestamo;
    private LocalDate fechaPrestamo;
    private LocalDate fechaEsperadaDevolucion;
    private EstadoPrestamo estado;
    private Libro libro;
    private Ejemplar ejemplar;

    public Prestamo(int idPrestamo, LocalDate fechaPrestamo, LocalDate fechaEsperadaDevolucion, Libro libro, Ejemplar ejemplar) {
        this.idPrestamo = idPrestamo;
        this.fechaPrestamo = fechaPrestamo;
        this.fechaEsperadaDevolucion = fechaEsperadaDevolucion;
        this.estado = EstadoPrestamo.ACTIVO;
        this.libro = libro;
        this.ejemplar = ejemplar;
        ejemplar.marcarPrestado();
        libro.marcarPrestado();
    }

    public boolean estaVencido(LocalDate fechaActual) {
        return fechaActual.isAfter(fechaEsperadaDevolucion);
    }

    public int diasRetraso(LocalDate fechaActual) {
        if (!estaVencido(fechaActual)) return 0;
        return (int) (fechaActual.toEpochDay() - fechaEsperadaDevolucion.toEpochDay());
    }

    public void marcarDevuelto() {
        this.estado = EstadoPrestamo.DEVUELTO;
        ejemplar.marcarDisponible();
        libro.marcarDisponible();
    }

    public int getIdPrestamo() { return idPrestamo; }
    public LocalDate getFechaEsperadaDevolucion() { return fechaEsperadaDevolucion; }
    public EstadoPrestamo getEstado() { return estado; }
    public Libro getLibro() { return libro; }
}

class Devolucion {
    public static final BigDecimal MULTA_POR_DIA = new BigDecimal("2.50");
    private int idDevolucion;
    private LocalDate fechaDevolucion;
    private int diasRetraso;
    private BigDecimal multaAplicada;
    private Prestamo prestamo;

    public Devolucion(int idDevolucion, Prestamo prestamo, LocalDate fechaDevolucion) {
        this.idDevolucion = idDevolucion;
        this.prestamo = prestamo;
        this.fechaDevolucion = fechaDevolucion;
        this.diasRetraso = calcularDiasRetraso();
        this.multaAplicada = calcularMulta();
        prestamo.marcarDevuelto();
    }

    public int calcularDiasRetraso() {
        return prestamo.diasRetraso(fechaDevolucion);
    }

    public BigDecimal calcularMulta() {
        if (diasRetraso <= 0) return BigDecimal.ZERO;
        return MULTA_POR_DIA.multiply(new BigDecimal(diasRetraso));
    }

    public boolean tieneMulta() {
        return multaAplicada.compareTo(BigDecimal.ZERO) > 0;
    }

    @Override
    public String toString() {
        return "Devolucion N°" + idDevolucion +
                " | Fecha: " + fechaDevolucion +
                " | Dias de retraso: " + diasRetraso +
                " | Multa: $" + multaAplicada;
    }
}

class Bibliotecario {
    private int idBibliotecario;
    private String nombre;
    private String email;
    private List<Prestamo> prestamosRealizados;

    public Bibliotecario(int idBibliotecario, String nombre, String email) {
        this.idBibliotecario = idBibliotecario;
        this.nombre = nombre;
        this.email = email;
        this.prestamosRealizados = new ArrayList<>();
    }

    public List<Libro> consultarCatalogo(Biblioteca biblioteca) {
        return biblioteca.getCatalogo();
    }

    public Prestamo prestarLibro(Biblioteca biblioteca, String isbn, LocalDate fechaLimite) {
        Libro libro = biblioteca.buscarLibro(isbn);
        if (libro == null || !libro.estaDisponible()) {
            System.out.println("Libro no disponible o no existe.");
            return null;
        }

        Ejemplar ej = null;
        for (Ejemplar e : libro.getEjemplares()) {
            if (e.getEstado() == EstadoEjemplar.DISPONIBLE) {
                ej = e;
                break;
            }
        }

        Prestamo p = new Prestamo(
                biblioteca.generarIdPrestamo(),
                LocalDate.now(),
                fechaLimite,
                libro,
                ej
        );
        prestamosRealizados.add(p);
        biblioteca.agregarPrestamo(p);
        System.out.println("Prestamo registrado correctamente.");

        if (fechaLimite.isBefore(LocalDate.now())) {
            System.out.println("ADVERTENCIA: La fecha limite ingresada ya paso.");
            System.out.println("Este prestamo generara multa desde el primer dia.");
        }
        return p;
    }

    public Devolucion devolverLibro(Biblioteca biblioteca, String isbn, LocalDate fechaDevolucion) {
        Prestamo prestamoActivo = null;
        for (Prestamo p : prestamosRealizados) {
            if (p.getLibro().getIsbn().equals(isbn) && p.getEstado() == EstadoPrestamo.ACTIVO) {
                prestamoActivo = p;
                break;
            }
        }

        if (prestamoActivo == null) {
            System.out.println("No hay prestamo activo para ese ISBN.");
            return null;
        }

        Devolucion d = new Devolucion(biblioteca.generarIdDevolucion(), prestamoActivo, fechaDevolucion);
        biblioteca.agregarDevolucion(d);

        if (d.tieneMulta()) {
            System.out.println("Libro devuelto CON RETRASO.");
            System.out.println("Multa a pagar: $" + d.calcularMulta());
        } else {
            System.out.println("Libro devuelto correctamente, sin multa.");
        }
        return d;
    }

    public String getNombre() { return nombre; }
    public List<Prestamo> getPrestamosRealizados() { return prestamosRealizados; }
}

class Biblioteca {
    private int idBiblioteca;
    private String nombre;
    private String direccion;
    private List<Libro> catalogo;
    private List<Prestamo> prestamos;
    private List<Devolucion> devoluciones;
    private int contadorPrestamos = 1;
    private int contadorDevoluciones = 1;

    public Biblioteca(int idBiblioteca, String nombre, String direccion) {
        this.idBiblioteca = idBiblioteca;
        this.nombre = nombre;
        this.direccion = direccion;
        this.catalogo = new ArrayList<>();
        this.prestamos = new ArrayList<>();
        this.devoluciones = new ArrayList<>();
    }

    public void agregarLibro(Libro libro) {
        catalogo.add(libro);
    }

    public List<Libro> getCatalogo() {
        return new ArrayList<>(catalogo);
    }

    public Libro buscarLibro(String isbn) {
        for (Libro l : catalogo) {
            if (l.getIsbn().equals(isbn)) return l;
        }
        return null;
    }

    public boolean verificarDisponibilidad(String isbn) {
        Libro l = buscarLibro(isbn);
        return l != null && l.estaDisponible();
    }

    public BigDecimal calcularMulta(Prestamo prestamo, LocalDate fechaDevolucion) {
        int dias = prestamo.diasRetraso(fechaDevolucion);
        if (dias <= 0) return BigDecimal.ZERO;
        return Devolucion.MULTA_POR_DIA.multiply(new BigDecimal(dias));
    }

    public int generarIdPrestamo() { return contadorPrestamos++; }
    public int generarIdDevolucion() { return contadorDevoluciones++; }
    public void agregarPrestamo(Prestamo p) { prestamos.add(p); }
    public void agregarDevolucion(Devolucion d) { devoluciones.add(d); }
}

// ──────────────────────────────────────────────────────────────
// CLASE PRINCIPAL
// ──────────────────────────────────────────────────────────────
public class SistemaBiblioteca {
    public static void main(String[] args) {
        Biblioteca biblioteca = new Biblioteca(1, "Biblioteca Central", "Calle Principal S/N");
        Bibliotecario bibliotecario = new Bibliotecario(101, "Ana Lopez", "ana@biblioteca.com");

        Libro l1 = new Libro("978-84-376-0494-7", "Cien años de soledad");
        l1.agregarEjemplar(new Ejemplar(1));
        l1.agregarEjemplar(new Ejemplar(2));

        Libro l2 = new Libro("978-84-670-0210-6", "Don Quijote de la Mancha");
        l2.agregarEjemplar(new Ejemplar(3));

        biblioteca.agregarLibro(l1);
        biblioteca.agregarLibro(l2);

        Scanner sc = new Scanner(System.in);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        int opcion;

        System.out.println("=== SISTEMA DE BIBLIOTECA ===");
        System.out.println("Usuario: " + bibliotecario.getNombre());

        do {
            System.out.println("\n--- MENU PRINCIPAL ---");
            System.out.println("1. Consultar catalogo");
            System.out.println("2. Verificar disponibilidad");
            System.out.println("3. Realizar prestamo");
            System.out.println("4. Devolver libro");
            System.out.println("5. Salir");
            System.out.print("Seleccione una opcion: ");
            opcion = sc.nextInt();
            sc.nextLine();

            switch (opcion) {
                case 1:
                    System.out.println("\nCATALOGO:");
                    for (Libro li : bibliotecario.consultarCatalogo(biblioteca)) {
                        String disp = li.estaDisponible() ? "Disponible" : "Prestado";
                        System.out.printf("ISBN: %s | Titulo: %s | %s%n", li.getIsbn(), li.getTitulo(), disp);
                    }
                    break;

                case 2:
                    System.out.print("Ingrese ISBN: ");
                    String isbnConsulta = sc.nextLine();
                    boolean disp = biblioteca.verificarDisponibilidad(isbnConsulta);
                    System.out.println(disp ? "Disponible" : "No disponible");
                    break;

                case 3:
                    System.out.print("ISBN del libro: ");
                    String isbnP = sc.nextLine();
                    System.out.print("Fecha limite devolucion (dd/MM/yyyy): ");
                    String fechaStr = sc.nextLine();
                    try {
                        LocalDate fechaLimite = LocalDate.parse(fechaStr, formatter);
                        bibliotecario.prestarLibro(biblioteca, isbnP, fechaLimite);
                    } catch (DateTimeParseException e) {
                        System.out.println("Formato de fecha invalido.");
                    }
                    break;

                case 4:
                    System.out.print("ISBN del libro: ");
                    String isbnD = sc.nextLine();
                    System.out.print("Fecha de devolucion (dd/MM/yyyy): ");
                    String fechaDevStr = sc.nextLine();
                    try {
                        LocalDate fechaDev = LocalDate.parse(fechaDevStr, formatter);
                        bibliotecario.devolverLibro(biblioteca, isbnD, fechaDev);
                    } catch (DateTimeParseException e) {
                        System.out.println("Formato de fecha invalido.");
                    }
                    break;

                case 5:
                    System.out.println("Saliendo del sistema...");
                    break;

                default:
                    System.out.println("Opcion no valida.");
            }

        } while (opcion != 5);

        sc.close();
    }
}