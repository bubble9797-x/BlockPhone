package dev.blockphone.client;

import java.util.*;
import java.nio.file.*;
import java.math.*;
import dev.blockphone.Data.Place;
import dev.blockphone.FilesStore;

final class Local {
    static final class Note {
        String folder = "Notes", body = "";
        boolean checklist;
        Set<Integer> checked = new HashSet<>();
    }
    String wallpaper = "Lagoon", theme = "Ocean", color = "black", sound = "drop";
    boolean dark = true, quiet, reduced, transitions = true, overlay = true, tint, lock = true;
    int scale = 94, volume = 60;
    Set<String> hidden = new HashSet<>(), denied = new HashSet<>(), stars = new HashSet<>();
    Map<String,Place> pins = new LinkedHashMap<>();
    Map<String,Map<String,Integer>> terrain = new LinkedHashMap<>();
    List<String> history = new ArrayList<>();
    List<Note> notes = new ArrayList<>();
    transient Path file;
    transient boolean dirty;

    static Local load(Path dir) {
        Path path = dir.resolve("local.json");
        Local l = FilesStore.read(path,Local.class,new Local());
        l.file = path;
        return l;
    }
    void save() {
        if (dirty && file!=null) { FilesStore.save(file,this); dirty=false; }
    }
    void explore(Place p, int rgb) {
        if (denied.contains("Maps") || hidden.contains("Maps")) return;
        Map<String,Integer> cells = terrain.computeIfAbsent(p.dimension(),k -> new LinkedHashMap<>());
        String key = p.x()+","+p.z();
        if (!Objects.equals(cells.put(key,rgb),rgb)) dirty=true;
        if (cells.size()>16384) cells.remove(cells.keySet().iterator().next());
    }
    static final class Calculator {
        String display="0", op="";
        BigDecimal left=BigDecimal.ZERO;
        boolean newNumber=true;
        void press(String key, List<String> history) {
            try {
                switch (key) {
                    case "AC" -> { display="0"; op=""; newNumber=true; }
                    case "±" -> display=decimal().negate().toPlainString();
                    case "%" -> display=decimal().movePointLeft(2).stripTrailingZeros().toPlainString();
                    case "+","−","×","÷","=" -> {
                        BigDecimal b=decimal();
                        if (!op.isEmpty() && !newNumber) {
                            BigDecimal value=switch(op) {
                                case "+" -> left.add(b);
                                case "−" -> left.subtract(b);
                                case "×" -> left.multiply(b,MathContext.DECIMAL64);
                                default -> left.divide(b,MathContext.DECIMAL64);
                            };
                            display=value.stripTrailingZeros().toPlainString();
                            if (display.length()>60) throw new ArithmeticException();
                            history.addFirst(left.toPlainString()+" "+op+" "+b.toPlainString()+" = "+display);
                            if (history.size()>40) history.removeLast();
                        }
                        left=decimal();
                        op=key.equals("=")?"":key;
                        newNumber=true;
                    }
                    default -> {
                        if (newNumber) display="0";
                        if (display.length()<16 && !(key.equals(".") && display.contains(".")))
                            display=display.equals("0") && !key.equals(".") ? key : display+key;
                        newNumber=false;
                    }
                }
            } catch (ArithmeticException | NumberFormatException ex) { display="Error"; op=""; newNumber=true; }
        }
        private BigDecimal decimal() { return new BigDecimal(display); }
    }
}
