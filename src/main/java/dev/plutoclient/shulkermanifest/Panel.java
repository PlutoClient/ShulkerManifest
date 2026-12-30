package dev.plutoclient.shulkermanifest;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.io.IOException;

/** Shared native screen. Each mod ships an isolated copy in its own package. */
abstract class Panel extends Screen {
    static final int ACCENT = 0xfff5ba76;
    static final int INK = 0xffeef3fa;
    static final int MUTED = 0xffa8bacb;
    final Path dir = FabricLoader.getInstance().getGameDir().resolve("shulkermanifest");
    final List<String> lines = new ArrayList<>();
    final List<ButtonWidget> actions = new ArrayList<>();
    String hint, summary = "", notice = "";
    private String initial;
    private TextFieldWidget field;
    int left, top, w, h, body, view, graphic, scroll;
    private int rowX, rowW, visible;
    boolean busy;
    private boolean error;
    private int barX;

    Panel(String hint, String initial) {
        super(Text.literal("ShulkerManifest"));
        this.hint = hint;
        this.initial = initial;
    }
    abstract void controls();
    void start() {}
    void enter() {}
    void onRow(int index) {}
    void paint(DrawContext ctx, int x, int y, int size, int mx, int my) {}
    void onGraphic(int x, int y, int size) {}
    int diagramSize() { return 0; }
    int rowColor(int index) { return INK; }
    void dropped(List<Path> paths) { throw new IllegalArgumentException("This tool does not import files."); }
    boolean started;

    @Override protected final void init() {
        if (field != null) initial = field.getText();
        clearChildren();
        actions.clear();
        w = Math.min(540, width - 12);
        h = Math.min(340, height - 10);
        left = (width - w) / 2;
        top = (height - h) / 2;
        field = new TextFieldWidget(textRenderer, left+9, top+36, w-18, 18, Text.literal(hint));
        field.setMaxLength(512);
        field.setText(initial);
        field.setChangedListener(s -> initial = s);
        addDrawableChild(field);
        barX = left+8;
        controls();
        body = top+99;
        view = h-146;
        visible = Math.max(1, view/12);
        button("Folder", left+8, top+h-26, 59, () -> {
            Files.createDirectories(dir);
            Util.getOperatingSystem().open(dir);
        });
        button("Copy list", left+70, top+h-26, 65, () -> {
            if (lines.isEmpty()) throw new IllegalArgumentException("No results to copy.");
            client.keyboard.setClipboard(String.join("\n", lines));
            info("Copied " + lines.size() + " rows.");
        });
        button("▲", left+w-121, top+h-26, 24, () -> move(-visible));
        button("▼", left+w-95, top+h-26, 24, () -> move(visible));
        button("Done", left+w-68, top+h-26, 60, this::close);
        if (!started) {
            started = true;
            attempt(this::start);
        }
        lock(busy);
    }

    @FunctionalInterface interface Work<T> { T run() throws Exception; }
    @FunctionalInterface interface Action { void run() throws Exception; }

    void attempt(Action action) {
        try { action.run(); }
        catch (Exception e) { fail(e); }
    }
    private ButtonWidget button(String label, int x, int y, int width, Action action) {
        return addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> attempt(action))
                .dimensions(x, y, width, 18).build());
    }
    ButtonWidget action(String label, int parts, Action action) {
        int space = (w-16+3)/parts;
        var b = button(label,barX,top+59,space-3,action);
        actions.add(b);
        barX += space;
        return b;
    }
    void lock(boolean value) {
        busy = value;
        for (var button : actions) button.active = !value;
        field.setEditable(!value);
    }
    <T> void job(String label, Work<T> work, Consumer<T> finish) {
        if (busy) return;
        lock(true);
        info(label);
        CompletableFuture.supplyAsync(() -> {
            try { return work.run(); }
            catch (Exception e) { throw new java.util.concurrent.CompletionException(e); }
        }).whenComplete((value, problem) -> client.execute(() -> {
            lock(false);
            if (problem != null) fail(problem.getCause() == null ? problem : problem.getCause());
            else attempt(() -> { info(""); finish.accept(value); });
        }));
    }
    void info(String message) { notice = message; error = false; }
    void fail(Throwable t) {
        notice = Objects.toString(t.getMessage(), t.getClass().getSimpleName());
        error = true;
    }
    String input() { return field.getText().strip(); }
    void input(String value) { field.setText(value); }
    void reset(String text) { summary = text; lines.clear(); scroll = 0; info(""); }
    void move(int delta) { scroll = Math.clamp(scroll + delta, 0, Math.max(0, lines.size()-visible)); }
    void save(String name, Work<byte[]> data) {
        job("Writing " + name, () -> {
            Files.createDirectories(dir);
            Path out = dir.resolve(name);
            Files.write(out, data.run(), StandardOpenOption.CREATE_NEW);
            return out;
        }, p -> info("Saved " + p.getFileName() + "  /  Folder to view"));
    }
    static String timed(String base, String ext) { return base+"-"+System.currentTimeMillis()+"."+ext; }
    static String csv(Object... cells) {
        StringJoiner out = new StringJoiner(",", "", "\r\n");
        for (Object cell : cells) {
            String s = String.valueOf(cell);
            if (cell instanceof String && s.stripLeading().matches("(?s)^[=+@-].*")) s = "'"+s;
            out.add("\""+s.replace("\"","\"\"")+"\"");
        }
        return out.toString();
    }
    static void require(boolean ok, String msg) {
        if (!ok) throw new IllegalArgumentException(msg);
    }
    static String readSmall(Path path) throws IOException {
        require(Files.isRegularFile(path) && Files.size(path)<=1000000,"Use a text file up to 1 MB.");
        return Files.readString(path);
    }
    void text(DrawContext c,String msg,int x,int y,int max,int color) {
        if (max<8) return;
        c.drawText(textRenderer, textRenderer.getWidth(msg)>max ?
                textRenderer.trimToWidth(msg,max-8)+"…" : msg, x,y,color,false);
    }
    @Override public void renderBackground(DrawContext c, int mx, int my, float dt) { /* painted before content */ }
    @Override public void render(DrawContext c,int mx,int my,float dt) {
        super.renderBackground(c,mx,my,dt);
        c.fill(left,top,left+w,top+h,0xff101823);
        c.fill(left,top,left+w,top+2,ACCENT);
        text(c,title.getString(),left+9,top+8,w-130,ACCENT);
        String count = lines.isEmpty()?"":(scroll+1)+"–"+Math.min(scroll+visible,lines.size())+" / "+lines.size();
        text(c,count,left+w-10-textRenderer.getWidth(count),top+8,115,MUTED);
        text(c,hint,left+9,top+22,w-18,MUTED);
        text(c,summary,left+9,top+84,w-18,ACCENT);
        graphic = Math.min(Math.min(view,w/2-6),diagramSize());
        rowX = left+8+(graphic>0?graphic+7:0);
        rowW = left+w-8-rowX;
        if (graphic>0) paint(c,left+8,body,graphic,mx,my);
        move(0);
        for (int i=0;i<visible && scroll+i<lines.size();i++) {
            int y = body+12*i;
            boolean hover = mx>=rowX && mx<rowX+rowW && my>=y && my<y+12;
            c.fill(rowX,y,rowX+rowW,y+12,hover?0xff34485d:i%2==0?0xff1e2c3c:0xff182432);
            String line = lines.get(i+scroll);
            text(c,line,rowX+4,y+2,rowW-8,rowColor(i+scroll));
            if (hover && textRenderer.getWidth(line)>rowW-8)
                setTooltip(textRenderer.wrapLines(Text.literal(line),Math.min(340,width-30)));
        }
        text(c,notice.isEmpty()?"Scroll for more  /  Esc to close":notice,left+9,top+h-40,w-18,error?0xffff9888:MUTED);
        super.render(c,mx,my,dt);
    }
    @Override public boolean mouseClicked(double x,double y,int btn) {
        if (btn==0 && !busy && y>=body && y<body+view) {
            if (x>=left+8 && x<left+8+graphic && y<body+graphic) {
                attempt(()->onGraphic((int)x-left-8,(int)y-body,graphic));
                return true;
            }
            int row=(int)((y-body)/12);
            if (x>=rowX && x<rowX+rowW && row<visible && row+scroll<lines.size()) {
                attempt(()->onRow(scroll+row));
                return true;
            }
        }
        return super.mouseClicked(x,y,btn);
    }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical) {
        move((int)-Math.signum(vertical)*3);
        return true;
    }
    @Override public boolean keyPressed(int key,int scan,int mods) {
        if ((key==257||key==335) && field.isFocused() && !busy) { attempt(this::enter); return true; }
        return super.keyPressed(key,scan,mods);
    }
    @Override public void filesDragged(List<Path> paths) {
        if (!busy && !paths.isEmpty()) attempt(()->dropped(List.copyOf(paths)));
    }
    @Override public boolean shouldPause() { return true; }
}
