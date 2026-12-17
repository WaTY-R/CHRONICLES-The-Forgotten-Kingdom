package chronicles.expansion;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class DialogueChecks {
    public static void main(String[] args) throws Exception {
        assert FactTopic.classify("Что тебе известно о местных ремёслах и дорогах? Расскажи кратко.")==FactTopic.ROUTES;
        assert FactTopic.classify("Как называется эта деревня?")==FactTopic.NAME;
        assert FactTopic.classify("What do you sell in this village?")==FactTopic.STOCK;
        assert FactTopic.classify("Какие здания в поселении?")==FactTopic.BUILDINGS;
        assert FactTopic.classify("Расскажи о ремёслах")==FactTopic.CENSUS;
        assert FactTopic.classify("Казна деревни")==FactTopic.STORES;
        assert FactTopic.classify("Запомни название моей деревни")==FactTopic.NONE;
        assert FactTopic.classify("Tell me a legend")==FactTopic.NONE;
        assert FactTopic.legend("Расскажи короткую легенду о звёздах.");
        assert FactTopic.legend("Tell me a legend");
        assert !FactTopic.legend("Это легенда?");
        assert Stories.speak("Расскажи легенду",false,true,false,"x").contains("небо");
        assert Stories.speak("Что делать?",false,true,false,"next").contains("next");
        assert Stories.speak("Как взять кирку?",false,false,true,"").contains("F4");
        assert FactTopic.classify("Какие новости?")==FactTopic.RECORD;
        assert Stories.speak("Как помочь?",false,true,false,"").contains("settlement supply");
        assert Stories.speak("Где печати?",false,true,false,"goal").contains("goal");
        var config=Files.createTempFile("chronicles-test",".properties");
        var server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        var workers=Executors.newCachedThreadPool();
        var mode=new AtomicInteger();
        var entered=new CountDownLatch(1);
        var model=new LocalDialogueModel(server.getAddress().getPort());
        server.setExecutor(workers);
        server.createContext("/health",e->{try(e){e.sendResponseHeaders(200,-1);}});
        server.createContext("/v1/chat/completions",e->{
            try(e){
                e.getRequestBody().readAllBytes();
                int step=mode.get();
                if(step==3){e.getResponseHeaders().set("Location","/health");e.sendResponseHeaders(302,-1);return;}
                e.sendResponseHeaders(200,0);
                String frame="data: {\"choices\":[{\"delta\":{\"content\":\"Привет\"}}]}\n\n";
                var body=e.getResponseBody();
                if(step==6)frame=frame.replace("\"Привет\"","true");
                if(step==7)frame=frame.replace("\"Привет\"","[\"Привет\"]");
                if(step==8)frame=frame.replace("Привет","a".repeat(3001));
                if(step==9)body.write(new byte[]{(byte)0xc3,0x28,10,10});
                if(step==10)body.write("data: {}\n\n".getBytes(StandardCharsets.UTF_8));
                if(step==11)body.write("data: {\"choices\":[],\"usage\":{}}\n\n".getBytes(StandardCharsets.UTF_8));
                body.write((step==1?"data: {bad\n\n":frame).getBytes(StandardCharsets.UTF_8));
                body.flush();
                if(step==4)entered.countDown();
                if(step==4||step==5)try{Thread.sleep(3500);}catch(InterruptedException stop){return;}
                if(step!=2)body.write("data: [DONE]\n\n".getBytes(StandardCharsets.UTF_8));
            }
        });
        try{
            Files.writeString(config,"messageLimit=300\nbad=\\uZZZZ");
            model.load(config);
            assert model.limit()==2000;
            Files.writeString(config,"responseTimeoutSeconds=1\nmessageLimit=9999");
            model.load(config);
            assert model.limit()==4000 && model.timeoutNanos()==2_000_000_000L;
            Files.writeString(config,"scriptedOnly=true");
            model.load(config);
            assert model.scripted();
            Files.writeString(config,"responseTimeoutSeconds=2");
            model.load(config);
            assert !model.scripted();
            server.start();
            var payload=new JsonObject();
            assert model.stream(new LocalDialogueModel.Request(),payload,x->{}).equals("Привет");
            mode.set(11);
            assert model.stream(new LocalDialogueModel.Request(),payload,x->{}).equals("Привет");
            for(int step:new int[]{1,2,3,5,6,7,8,9,10}){
                mode.set(step);
                try{model.stream(new LocalDialogueModel.Request(),payload,x->{});throw new AssertionError(step);}
                catch(IOException expected){if(step==5)assert expected instanceof java.net.SocketTimeoutException;}
            }
            mode.set(4);
            var request=new LocalDialogueModel.Request();
            var result=workers.submit(()->model.stream(request,payload,x->{}));
            assert entered.await(3,TimeUnit.SECONDS);
            mode.set(0);
            var other=workers.submit(()->model.stream(new LocalDialogueModel.Request(),new JsonObject(),x->{}));
            request.cancel();
            assert other.get(3,TimeUnit.SECONDS).equals("Привет");
            try{result.get(3,TimeUnit.SECONDS);throw new AssertionError("cancel ignored");}
            catch(ExecutionException e){assert e.getCause() instanceof IOException || e.getCause() instanceof CancellationException;}
            mode.set(0);
            assert model.stream(new LocalDialogueModel.Request(),payload,x->{}).equals("Привет");
            server.stop(0);
            assert !model.healthy();
            try{model.stream(new LocalDialogueModel.Request(),payload,x->{});throw new AssertionError("offline");}
            catch(IOException expected){}
            System.out.println("PASS factual routing, invalid config, invalid UTF-8, non-text deltas, usage, size limit, malformed/truncated SSE, redirect, timeout, cancellation, reuse, offline");
        }finally{
            server.stop(0);
            model.stop();
            workers.shutdownNow();
            Files.deleteIfExists(config);
        }
    }
}
