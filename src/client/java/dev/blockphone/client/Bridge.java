package dev.blockphone.client;

import dev.blockphone.Data.*;
import java.util.List;
import java.awt.image.BufferedImage;

interface Bridge {
    Place here();
    long worldTime();
    void send(Action action);
    void close();
    void capture();
    List<String> photos();
    BufferedImage photo(String name);
    void delete(String name);
    void alert(String text);
    String clipboard();
}
