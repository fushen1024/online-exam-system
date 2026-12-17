import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.exam.common.BizException;
import com.exam.entity.*;
import com.exam.mapper.*;
import com.exam.service.questiontype.*;
import com.exam.service.questionimport.*;
import com.exam.service.questionimport.impl.*;
import org.springframework.web.multipart.MultipartFile;
class QuestionImportCheck {
 @SuppressWarnings("unchecked") static <T> T proxy(Class<T> t, InvocationHandler h) {
 return (T) Proxy.newProxyInstance(t.getClassLoader(), new Class<?>[]{t}, h); }
 static void check(boolean value, String name, List<String> fails) {if (!value) fails.add(name);}
 public static void main(String[] args) {
 var fails = new ArrayList<String>();
 var q = new QuestionType(); q.setId(1L); q.setName("Test type"); q.setAnswerForm("SINGLE"); q.setEnabled(1);
 int[] writes={0};
 int[] optionWrites={0};
 List<Question> existingQuestions = new ArrayList<>();
 var svc = new QuestionImportServiceImpl(proxy(QuestionMapper.class,(p,m,a)-> {
 switch(m.getName()) {
 case "selectIdAndHashAll": return List.of();
 case "selectIdAndHashByStemHashes": return existingQuestions;
 case "batchInsert": writes[0]++; return 1;
 default: throw new IllegalStateException(m.getName());
 }}),proxy(QuestionOptionMapper.class,(p,m,a)->{optionWrites[0]++;return 1;}),proxy(QuestionTypeService.class,(p,m,a)->switch(m.getName()){
 case "listVisibleTypes" -> List.of(q);
 case "findByName" -> q;
 default -> throw new IllegalStateException(m.getName());
 }),new ImportPreviewCache());
 String template = """
 {"schemaVersion":"1.0","questions":[{"typeName":"Test type","stem":"Sample question","answer":"A","options":[{"label":"A","content":"Yes"},{"label":"B","content":"No"}],"difficulty":%s}]}
 """;
 java.util.function.Function<String,MultipartFile> file = n -> {
 byte[] data=template.formatted(n).getBytes(StandardCharsets.UTF_8);
 return proxy(MultipartFile.class, (p,m,a)->switch(m.getName()){
 case "isEmpty" -> false; case "getSize" -> (long)data.length; case "getBytes" -> data;
 default -> throw new IllegalStateException(m.getName());
 });};
 check(svc.preview(1L,file.apply("2.5")).getInvalid()==1, "fractional difficulty", fails);
 var prev=svc.preview(1L,file.apply("2"));
 check(prev.getValid()==1,"integer difficulty",fails);
 for(String change:List.of("disabled","changed answer form")){
  q.setEnabled("disabled".equals(change)?0:1);
  q.setAnswerForm("disabled".equals(change)?"SINGLE":"MULTI");
  writes[0]=0; boolean rejected=false;
  try {svc.confirm(1L,prev.getImportId());} catch(BizException ex){rejected=true;}
  catch(IllegalStateException ex){if(!"selectIdAndHashByStemHashes".equals(ex.getMessage()))throw ex;}
  check(rejected && writes[0]==0,change,fails);
 }
 q.setEnabled(1); q.setAnswerForm("SINGLE");
 var existing = new Question();
 existing.setId(9L);
 existing.setStemHash(com.exam.util.HashUtil.stemHash("Sample question"));
 existingQuestions.add(existing);
 writes[0]=0;
 boolean duplicateRejected=false;
 try {svc.confirm(1L,prev.getImportId());} catch(BizException ex){duplicateRejected=true;}
 check(duplicateRejected && writes[0]==0 && optionWrites[0]==0, "duplicate added after preview", fails);
 var draft = new com.exam.service.question.QuestionDraft();
 draft.setAnswerForm("TEXT"); draft.setStem("Score validation"); draft.setReferenceAnswer("Sample answer");
 draft.setDefaultScorePresent(true);
 for (String value : List.of("0.1", "1.5", "1.5000", "9999.9")) {
  var score = new java.math.BigDecimal(value);
  draft.setDefaultScore(score);
  var result = com.exam.service.question.QuestionValidator.validate(draft);
  check(result.isValid() && result.getDefaultScore().compareTo(score)==0, "valid score "+value, fails);
 }
 for (String value : List.of("0", "-1", "0.09", "1.26", "9999.91", "10000")) {
  draft.setDefaultScore(new java.math.BigDecimal(value));
  var result = com.exam.service.question.QuestionValidator.validate(draft);
  check(result.getIssues().stream().anyMatch(issue -> "defaultScore".equals(issue.getField())), "invalid score "+value, fails);
 }
 draft.setDefaultScorePresent(false);
 var defaults = com.exam.service.question.QuestionValidator.validate(draft);
 check(defaults.isValid() && defaults.getDefaultScore().compareTo(java.math.BigDecimal.ONE)==0, "omitted score defaults to 1", fails);
 if(!fails.isEmpty()) throw new AssertionError(fails);
 System.out.println("Question import and score regressions passed");
 }
}
