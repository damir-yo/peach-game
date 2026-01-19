package test;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.Socket;
import java.io.IOException;
import java.io.PrintWriter;



public class DrawApp extends Application {
    private String role;

    double lastX;
    double lastY;

    @Override
    public void start(Stage stage) throws IOException {
        Socket socket = new Socket("localhost", 5000);
        BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        String serverMessage = in.readLine();
        System.out.println("Server - " + serverMessage);

        Label resultLabel = new Label("");
        Label wordLabel = new Label();
        Label roleLabel = new Label();

        HBox topBox = new HBox(40);

        BorderPane root = new BorderPane(); //контейнер, который хранит другие эл-ты интерфейса, по принципу:
                                            //вверх
                                        //лево  центр  право
                                            //низ

        Canvas canvas = new Canvas(800, 600);

        PrintWriter out = new PrintWriter(socket.getOutputStream(), true);


        root.setCenter(canvas); //задали, что канвас будет находиться в центре

        topBox.getChildren().addAll(wordLabel, roleLabel);

        root.setTop(topBox);

        GraphicsContext gc = canvas.getGraphicsContext2D();//создаем переменную gc, где GraphicsContex - карандаш,
                                                            // который будет рисовать на холсте канвас
        gc.setFill(Color.WHITE); //заливка белым фигур
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());//рисуем прямоугольник в левом верхнем углу канвас
                                                                        //и растягиваем его на длину и ширину канваса
        HBox tools = new HBox(10); //10 - расстояние м-ду элемениами
                                        //root.getChildren().add(canvas); //root.getChildren() - выдает список всех эл-ов, которые лежат внутри рута
                                        //.add(canvas) - положить канвас в контейнер рут
                                        //т.е положили холст для рисования в окно
        HBox guessPlace = new HBox(10);
        TextField guessField = new TextField();
        guessField.setPromptText("Input a word");

        Button guessButton = new Button("Guess");

        Scene scene = new Scene(root, 1100, 800); //создали сцену - содержимое окна, где главное эл-т это рут
        stage.setScene(scene);// помещение сцены внутрь окна
        stage.setTitle("Draw App");
        stage.show(); // нужно для того, чтобы окно было видимым

        Button redButton = new Button("Red");
        Button blueButton = new Button("Blue");
        Button greenButton = new Button("Green");
        Button blackButton = new Button("Black");
        Button eraserButton = new Button("Eraser");
        Button clearButton = new Button("Clear");

        Slider thicknessSlider = new Slider(1, 6, 1);
        thicknessSlider.setMajorTickUnit(1); //делаем так, чтобы шаг между делениями слайдера был равен 1
        thicknessSlider.setMinorTickCount(0); //убираем десятичные деления между числами слайдера
        thicknessSlider.setSnapToTicks(true); //добавляем прилипание к делениям
        Label thicknessLabel = new Label("Thickness is 1"); //лейбл - текст


        tools.getChildren().addAll(blackButton, redButton, blueButton, greenButton,
                eraserButton, thicknessSlider, thicknessLabel, clearButton);

        root.setBottom(tools);


        guessPlace.getChildren().addAll(guessField, guessButton, resultLabel);
        root.setRight(guessPlace);

        if(serverMessage.startsWith("ROLE")){
            String[] str = serverMessage.split(":");
            role = str[1];

            Platform.runLater(()->{
                boolean isDrawer = "DRAWER".equals(role);

                canvas.setDisable(!isDrawer);
                guessButton.setDisable(isDrawer);
                guessField.setDisable(isDrawer);

                redButton.setDisable(!isDrawer);
                blueButton.setDisable(!isDrawer);
                greenButton.setDisable(!isDrawer);
                blackButton.setDisable(!isDrawer);
                eraserButton.setDisable(!isDrawer);
                clearButton.setDisable(!isDrawer);
                thicknessSlider.setDisable(!isDrawer);
                thicknessLabel.setDisable(!isDrawer);
            });

        }
        System.out.println("connected to server");






        new Thread(() -> { //выносим ожидание данных в отдельный поток,
                            //тк если просто вставить этот код не делая отдельный поток, то он
                            //застрянет на моменте с readline
                            //постоянно слушает сервер, поэтому и вынесли в отдельный поток,
                            // и через отдельный поток Platform.runLater обновляем интерфейс
            try{
                String line;

                while ((line = in.readLine()) != null){
                    if (line.startsWith("DRAW")){
                        String data = line.substring(4); //убираем DRAW из массива
                        String[] xy = data.split(",");

                        double x1 = Double.parseDouble(xy[0]);
                        double y1 = Double.parseDouble(xy[1]);
                        double x2 = Double.parseDouble(xy[2]);
                        double y2 = Double.parseDouble(xy[3]);
                        Color color = Color.valueOf(xy[4]);
                        double width = Double.parseDouble(xy[5]);

                        Platform.runLater(() -> {
                            gc.setStroke(color);
                            gc.setLineWidth(width);
                            gc.strokeLine(x1, y1, x2, y2);
                        });


                    }
                    if(line.startsWith("RESULT")){
                        String[] parts = line.split(":");
                        String result = parts[1];

                        Platform.runLater(() -> {
                            if("CORRECT".equals(result)){
                                resultLabel.setText("Correct");
                                resultLabel.setTextFill(Color.GREEN);
                                guessField.setDisable(true);
                                guessButton.setDisable(true);

                            }else {
                                resultLabel.setText("Incorrect");
                                resultLabel.setTextFill(Color.RED);

                            }
                        });
                    }
                    if (line.startsWith("CLEAR")){
                        javafx.application.Platform.runLater(() -> {
                            gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
                            gc.setFill(Color.WHITE);
                            gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());


                            wordLabel.setText("");
                            roleLabel.setText("");

                            if(!"DRAWER".equals(role)){
                                guessField.setDisable(false);
                                guessButton.setDisable(false);
                            }


                        });
                    }

                    if (line.startsWith("ROLE")){
                        String[] parts = line.split(":");
                        role = parts[1];



                        Platform.runLater(() -> {
                            boolean isDrawer = "DRAWER".equals(role);

                            if (!isDrawer) {
                                wordLabel.setText("");
                            }

                            canvas.setDisable(!isDrawer);
                            guessButton.setDisable(isDrawer);

                            redButton.setDisable(!isDrawer);
                            blueButton.setDisable(!isDrawer);
                            greenButton.setDisable(!isDrawer);
                            blackButton.setDisable(!isDrawer);
                            eraserButton.setDisable(!isDrawer);
                            clearButton.setDisable(!isDrawer);
                            thicknessSlider.setDisable(!isDrawer);
                            thicknessLabel.setDisable(!isDrawer);

                            guessField.setDisable(isDrawer);
                        });

                    }

                    if (line.startsWith("WORD")){
                        String[] parts = line.split(":");
                        String word = parts[1];
                        Platform.runLater(() -> {
                            wordLabel.setText("draw ts:" + word);
                        });
                    }
                }
            } catch (IOException e) {
                throw new RuntimeException(e);
            }


        }).start();




        guessButton.setOnAction(e -> {
            String guess = guessField.getText();
            if(guess.isEmpty()){
                return;
            }

            out.println("GUESS:" + guess);
            guessField.clear();
        });



        redButton.setOnAction(event -> {
            gc.setStroke(Color.RED);
        });

        blueButton.setOnAction(event -> {
            gc.setStroke(Color.BLUE);
        });

        greenButton.setOnAction(event -> {
            gc.setStroke(Color.GREEN);
        });

        blackButton.setOnAction(event -> {
            gc.setStroke(Color.BLACK);
        });

        eraserButton.setOnAction(event -> {
            gc.setStroke(Color.WHITE);

        });

        clearButton.setOnAction(event -> {
            if (!"DRAWER".equals(role)){
                return;
            }
            out.println("CLEAR");
        });

        thicknessSlider.valueProperty().addListener((observable, oldValue, newValue) -> {
            double thickness = newValue.doubleValue();

            gc.setLineWidth(thickness); //тк метод работает только с дабл
            thicknessLabel.setText("Thickness is " +(int) thickness);

        });
        //.valueProperty() - хранит значение ползунка
        //.addListener - каждый раз, когда значения будут меняться, то нужно выполнять кусок кода



        canvas.setOnMousePressed(event -> {
            if (!"DRAWER".equals(role)) {
                return;
            }

            lastX = event.getX();
            lastY = event.getY();
        });


        canvas.setOnMouseDragged(event -> {
            if (!"DRAWER".equals(role)) {
                return;
            }

            double x = event.getX();
            double y = event.getY();
            //передаем данные в виде строки на сервер с помощью out, где out - PrintWriter, связанный с сокетом
            // PrintWriter out = new PrintWriter(socket.getOutputStream(), true); - создает объект,
            // который отправляет текст в сокет по потоку, без задержки
            out.println("DRAW" + lastX + "," + lastY + "," +
                    x + "," + y + "," + gc.getStroke() + "," + gc.getLineWidth());

            gc.strokeLine(lastX, lastY, x, y);
            lastX = x;
            lastY = y;
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}