package com.rikkei.incidentstream.controller;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * IncidentStreamController
 *
 * Cung cap API stream token phan hoi tu LLM ve giao dien theo thoi gian thuc
 * bang co che Server-Sent Events (SSE), phuc vu theo doi tien trinh phan tich
 * su co cho Ban dieu hanh Logistics ma khong bi "do" giao dien.
 *
 * Endpoint cho phep ghi de tham so cau hinh dong (temperature, maxTokens)
 * theo tung request de linh hoat dieu chinh do chinh xac cua mo hinh tuy
 * theo tinh chat nghiem trong cua su co.
 */
@RestController
@RequestMapping("/api/v1/incident")
public class IncidentStreamController {

    private final ChatModel chatModel;

    public IncidentStreamController(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    /**
     * API endpoint stream phan tich su co.
     *
     * @param rawMessage tin nhan tho mo ta su co can phan tich
     * @param temp       temperature dong (mac dinh 0.5) - cao = sang tao hon,
     *                   thap = xac dinh/on dinh hon
     * @param maxTokens  gioi han so token dau ra (mac dinh 1000)
     * @param response   ServerHttpResponse de gan header chong buffering
     * @return luong Flux<String> phat token theo co che SSE
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> streamIncidentAnalysis(
            @RequestParam("rawMessage") String rawMessage,
            @RequestParam(value = "temp", defaultValue = "0.5") Double temp,
            @RequestParam(value = "maxTokens", defaultValue = "1000") Integer maxTokens,
            ServerHttpResponse response) {

        // Ngan Nginx reverse proxy dem (buffer) du lieu lam "troi"/tre luong stream.
        // Header nay bao Nginx tat buffering cho response nay -> token duoc day
        // ve client ngay khi mo hinh sinh ra, khong cho gom du lieu.
        response.getHeaders().add("X-Accel-Buffering", "no");

        // Ghi de tham so dong cap-request bang OpenAiChatOptions.
        // Moi request co the mang temperature / maxTokens khac nhau ma khong
        // can sua cau hinh mac dinh trong application.yml.
        OpenAiChatOptions dynamicOptions = OpenAiChatOptions.builder()
                .temperature(temp)
                .maxTokens(maxTokens)
                .build();

        Prompt prompt = new Prompt(
                "Ban la tro ly phan tich su co Logistics. Hay phan tich su co sau "
                        + "va de xuat huong xu ly ngan gon, ro rang:\n\n" + rawMessage,
                dynamicOptions);

        // chatModel.stream(...) tra ve luong phan hoi phan ung (reactive).
        // Voi WebFlux + SSE, moi token duoc phat ngay khi co, giao dien cap
        // nhat theo thoi gian thuc thay vi doi toan bo phan hoi.
        return chatModel.stream(prompt)
                .map(chatResponse -> chatResponse.getResult().getOutput().getText());
    }
}
