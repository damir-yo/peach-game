package test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DrawServer {

    private static int clientCount = 0;
    static List<ClientThread> clients = new ArrayList<ClientThread>();
    private static final ExecutorService pool = Executors.newFixedThreadPool(10);
    static List<String> words = List.of("apple", "Arslanov", "ITIS", "cat");
    static String currentWord;

    static String randomWord(){
        int rand = (int)(Math.random()*words.size());
        return words.get(rand);
    }

    static String randomWordExcept(String prev){
        String word;
        do {
            int rand = (int)(Math.random()*words.size());
            word = words.get(rand);
        }while(word.equals(prev));
        return word;
    }


    public static void main(String[] args) throws IOException {
        ServerSocket serverSocket = new ServerSocket(5000);
        System.out.println("port is 5000");

        while (true) {
            Socket client = serverSocket.accept(); //ждем пока кто-то подключиться - СЕРВЕР ИМЕННО ЖДЕТ ИЗ-ЗА ACCEPT
            clientCount++;

            String role;

            if (clientCount == 1) {
                role = "DRAWER";
                currentWord = randomWord();
            }else{
                role = "GUESSER";
            }

            ClientThread thread = new ClientThread(client, role);
            clients.add(thread);
            //new Thread(thread).start();
            pool.execute(thread);
            System.out.println("client connected " + client + " " + role);

        }

    }

    static class ClientThread implements Runnable{
        private Socket client;
        private BufferedReader in;
        private PrintWriter out;
        private String role;

        public ClientThread(Socket client, String role) throws IOException {
            this.client = client;
            this.role = role;
            in = new BufferedReader(new InputStreamReader(client.getInputStream()));
            out = new PrintWriter(client.getOutputStream(), true);
        }

        public void sendMessage(String message){
            out.println(message);
        }

        @Override
        public void run() {
            try {
                String line;

                out.println("ROLE:" + role);
                if ("DRAWER".equals(role)){
                    out.println("WORD:" + currentWord);
                }

                while ((line = in.readLine()) != null) {
                    if (line.startsWith("DRAW")){
                        for (ClientThread client : clients) {
                            if (client != this) { //не отрисовываем тому, кто рисует
                                client.sendMessage(line);
                            }
                        }
                    }

                    if(line.startsWith("GUESS")){
                        String[] parts = line.split(":");
                        String guess = parts[1];

                        System.out.println("Guess" + guess);

                        if (guess.equalsIgnoreCase(currentWord)){
                            for(ClientThread client : clients){
                                client.sendMessage("RESULT:CORRECT");
                            }

                            for (ClientThread client : clients) {
                                if (client.role.equals("DRAWER")){
                                    client.role = "GUESSER";
                                }else {
                                    client.role = "DRAWER";
                                }

                                client.sendMessage("ROLE:" + client.role);
                            }

                            for (ClientThread client : clients) {
                                client.sendMessage("CLEAR");
                            }

                            currentWord = randomWordExcept(currentWord);
                            for (ClientThread client : clients) {
                                if ("DRAWER".equals(client.role)){
                                    client.sendMessage("WORD:" + currentWord);
                                }
                            }
                        }else {
                            this.sendMessage("RESULT:WRONG");
                        }
                    }
                    if (line.startsWith("CLEAR")){
                        for (ClientThread client : clients) {
                            client.sendMessage("CLEAR");
                        }
                    }


                }
            }catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}



//        //client.getInputStream() - получаем все, что отправили на сервер
//        //new InputStreamReader - преобразуем байты в текст
//
//
//        String inputLine;
//        while ((inputLine = in.readLine()) != null) { // в инпутлайн заносим то, что мы считали и выводим в консось
//            System.out.println(inputLine);
//        }