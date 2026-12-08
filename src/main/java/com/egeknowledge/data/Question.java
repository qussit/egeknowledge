package com.egeknowledge.data;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * A single ЕГЭ task. Plain data object serialised from JSON.
 * <p>
 * The JSON schema (one object per task, or an array of them):
 * <pre>
 * {
 *   "id": "fipi-2024-demo-5",
 *   "number": 5,
 *   "topic": "Кодирование информации",
 *   "difficulty": "easy|medium|hard",
 *   "text": "Полное условие задания",
 *   "code": "необязательно: код / таблица моноширинным текстом",
 *   "image": "необязательно: имя текстуры без расширения",
 *   "answerType": "number|string|numbers|strings|fields",
 *   "answers": ["правильный", "ответ"],
 *   "answerCount": 1,
 *   "ordered": true,
 *   "source": "Демоверсия ФИПИ 2024",
 *   "sourceId": "demo-2024",
 *   "sourceUrl": "https://...",
 *   "file": "необязательно: имя файла",
 *   "fileDescription": "необязательно",
 *   "explanation": "необязательно: разбор"
 * }
 * </pre>
 */
public final class Question {
    private String id = "";
    private int number = 1;
    private String topic = "";
    private String difficulty = "medium";
    private String text = "";
    private String code = "";
    private String image = "";
    private String answerType = "number";
    private List<String> answers = new ArrayList<>();
    @SerializedName("answerCount")
    private int answerCount = 1;
    private boolean ordered = true;
    private String source = "";
    @SerializedName("sourceId")
    private String sourceId = "";
    @SerializedName("sourceUrl")
    private String sourceUrl = "";
    private String file = "";
    @SerializedName("fileDescription")
    private String fileDescription = "";
    @SerializedName("fileUrl")
    private String fileUrl = "";
    private String explanation = "";

    public String getId() { return id; }
    public int getNumber() { return number; }
    public String getTopic() { return topic; }
    public String getDifficulty() { return difficulty == null ? "medium" : difficulty; }
    public String getText() { return text == null ? "" : text; }
    public String getCode() { return code == null ? "" : code; }
    public String getImage() { return image == null ? "" : image; }
    public AnswerType getAnswerType() { return AnswerType.from(answerType); }
    public List<String> getAnswers() { return answers == null ? new ArrayList<>() : answers; }
    public int getAnswerCount() { return answerCount <= 0 ? 1 : answerCount; }
    public boolean isOrdered() { return ordered; }
    public String getSource() { return source == null ? "" : source; }
    public String getSourceId() { return sourceId == null ? "" : sourceId; }
    public String getSourceUrl() { return sourceUrl == null ? "" : sourceUrl; }
    public String getFile() { return file == null ? "" : file; }
    public String getFileDescription() { return fileDescription == null ? "" : fileDescription; }
    public String getFileUrl() { return fileUrl == null ? "" : fileUrl; }
    public String getExplanation() { return explanation == null ? "" : explanation; }

    public boolean hasCode() { return !getCode().isEmpty(); }
    public boolean hasImage() { return !getImage().isEmpty(); }
    public boolean hasFile() { return !getFile().isEmpty(); }
    public boolean hasFileUrl() { return !getFileUrl().isEmpty(); }

    /**
     * @return true when this question is structurally valid and can be used.
     */
    public boolean validate() {
        if (id == null || id.trim().isEmpty()) return false;
        if (number < 1 || number > 27) return false;
        if (text == null || text.trim().isEmpty()) return false;
        if (answers == null || answers.isEmpty()) return false;
        if (getAnswerCount() < 1) return false;
        if (getAnswerType() == AnswerType.FIELDS && answers.size() < getAnswerCount()) return false;
        return true;
    }
}
