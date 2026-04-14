import java.io.*;
import java.net.*;
import java.util.Scanner;

public class App {

    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println("Uso: java App [servidor|cliente]");
            return;
        }

        switch (args[0].toLowerCase()) {
            case "servidor" -> iniciarServidor();
            case "cliente"  -> iniciarCliente();
            default         -> System.out.println("Argumento inválido. Usá 'servidor' o 'cliente'.");
        }
    }

    // ------------------------------------------------------------------ //
    //  SERVIDOR                                                            //
    // ------------------------------------------------------------------ //
    static void iniciarServidor() {
        int puerto = 5001;

        try (ServerSocket serverSocket = new ServerSocket(puerto)) {
            System.out.println("Servidor iniciado. Esperando conexión en el puerto " + puerto + "...");

            Socket socketCliente = serverSocket.accept();
            System.out.println("¡Cliente conectado! IP: " + socketCliente.getInetAddress());

            BufferedReader entrada = new BufferedReader(new InputStreamReader(socketCliente.getInputStream()));
            PrintWriter    salida  = new PrintWriter(socketCliente.getOutputStream(), true);

            String mensajeRecibido;
            while ((mensajeRecibido = entrada.readLine()) != null) {
                System.out.println("Log Servidor - Recibido: " + mensajeRecibido);

                if (mensajeRecibido.equalsIgnoreCase("SALIR")) {
                    System.out.println("El cliente ha cerrado la conexión.");
                    salida.println("Desconectado. ¡Nos vemos!");
                    break;
                }

                if (mensajeRecibido.startsWith("*RESOLVE ")) {
                    String operacion = mensajeRecibido.replace("*RESOLVE ", "").replace("\"", "").trim();
                    try {
                        double resultado = evaluarMatematica(operacion);
                        salida.println("El resultado es: " + resultado);
                    } catch (Exception e) {
                        salida.println("Error al resolver la ecuación. Verifica el formato.");
                    }
                } else {
                    salida.println("Recibido el mensaje: " + mensajeRecibido);
                }
            }

            socketCliente.close();
            System.out.println("Servidor apagado.");

        } catch (IOException e) {
            System.out.println("Error en el servidor: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ //
    //  CLIENTE                                                             //
    // ------------------------------------------------------------------ //
    static void iniciarCliente() {
        String host   = "localhost";
        int    puerto = 5001;

        try (Socket socket = new Socket(host, puerto);
             BufferedReader entrada  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter    salida   = new PrintWriter(socket.getOutputStream(), true);
             Scanner        scanner  = new Scanner(System.in)) {

            System.out.println("Conectado al servidor.");
            System.out.println("Escribe tus mensajes. (Escribe 'SALIR' para cortar la comunicación).");
            System.out.println("Para probar cálculos envía algo como: *RESOLVE \"45*23/54+234\"");

            while (true) {
                System.out.print("Tú: ");
                String mensaje = scanner.nextLine();

                salida.println(mensaje);

                String respuesta = entrada.readLine();
                if (respuesta != null) {
                    System.out.println("Servidor responde: " + respuesta);
                }

                if (mensaje.equalsIgnoreCase("SALIR")) break;
            }

            System.out.println("Comunicación finalizada.");

        } catch (IOException e) {
            System.out.println("No se pudo conectar al servidor. Asegúrate de iniciar primero con: java App servidor");
        }
    }

    // ------------------------------------------------------------------ //
    //  EVALUADOR MATEMÁTICO                                                //
    // ------------------------------------------------------------------ //
    public static double evaluarMatematica(final String str) {
        return new Object() {
            int pos = -1, ch;

            void nextChar() {
                ch = (++pos < str.length()) ? str.charAt(pos) : -1;
            }

            boolean eat(int charToEat) {
                while (ch == ' ') nextChar();
                if (ch == charToEat) { nextChar(); return true; }
                return false;
            }

            double parse() {
                nextChar();
                double x = parseExpression();
                if (pos < str.length()) throw new RuntimeException("Inesperado: " + (char) ch);
                return x;
            }

            double parseExpression() {
                double x = parseTerm();
                for (;;) {
                    if      (eat('+')) x += parseTerm();
                    else if (eat('-')) x -= parseTerm();
                    else return x;
                }
            }

            double parseTerm() {
                double x = parseFactor();
                for (;;) {
                    if      (eat('*')) x *= parseFactor();
                    else if (eat('/')) x /= parseFactor();
                    else return x;
                }
            }

            double parseFactor() {
                if (eat('+')) return  parseFactor();
                if (eat('-')) return -parseFactor();
                double x;
                int startPos = this.pos;
                if (eat('(')) {
                    x = parseExpression();
                    eat(')');
                } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                    while ((ch >= '0' && ch <= '9') || ch == '.') nextChar();
                    x = Double.parseDouble(str.substring(startPos, this.pos));
                } else {
                    throw new RuntimeException("Inesperado: " + (char) ch);
                }
                return x;
            }
        }.parse();
    }
}
