/*
 * This software Copyright by the RPTools.net development team, and
 * licensed under the Affero GPL Version 3 or, at your option, any later
 * version.
 *
 * RPTools Source Code is distributed in the hope that it will be
 * useful, but WITHOUT ANY WARRANTY; without even the implied warranty
 * of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 *
 * You should have received a copy of the GNU Affero General Public
 * License * along with this source Code.  If not, please visit
 * <http://www.gnu.org/licenses/> and specifically the Affero license
 * text at <http://www.gnu.org/licenses/agpl.html>.
 */
package net.rptools;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import net.rptools.parser.MapVariableResolver;
import net.rptools.parser.Parser;
import net.rptools.parser.ParserException;
import net.rptools.parser.VariableResolver;
import net.rptools.parser.function.AbstractFunction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class CaseInsensitiveHashMapTest {
  private Locale originalLocale;

  @BeforeEach
  public void setTurkishLocale() {
    originalLocale = Locale.getDefault();
    Locale.setDefault(Locale.forLanguageTag("tr-TR"));
  }

  @AfterEach
  public void restoreLocale() {
    Locale.setDefault(originalLocale);
  }

  @Test
  public void turkishLocaleIsActive() {
    // Guards the other tests: "I".toLowerCase() must be dotless i here.
    assertEquals("\u0131", "I".toLowerCase());
  }

  @Test
  public void getPutContainsKeyIgnoreCaseUnderTurkishLocale() {
    CaseInsensitiveHashMap<String> map = new CaseInsensitiveHashMap<>();
    map.put("If", "value");

    assertTrue(map.containsKey("if"));
    assertTrue(map.containsKey("IF"));
    assertTrue(map.containsKey("iF"));
    assertEquals("value", map.get("if"));
    assertEquals("value", map.get("IF"));

    map.put("IF", "other");
    assertEquals(1, map.size());
    assertEquals("other", map.get("if"));
    assertEquals("other", map.remove("If"));
    assertTrue(map.isEmpty());
  }

  @Test
  public void nullKeyIsSupported() {
    CaseInsensitiveHashMap<String> map = new CaseInsensitiveHashMap<>();
    assertNull(map.put(null, "first"));
    assertTrue(map.containsKey(null));
    assertEquals("first", map.get(null));
    assertEquals("first", map.put(null, "second"));
    assertEquals(1, map.size());
    assertEquals("second", map.remove(null));
    assertTrue(map.isEmpty());
  }

  @Test
  public void keySetIsLowerCasedWithRootLocale() {
    CaseInsensitiveHashMap<String> map = new CaseInsensitiveHashMap<>();
    map.put("WIDTH", "x");
    assertTrue(map.keySet().contains("width"));
    assertTrue(map.keySetRaw().contains("WIDTH"));
  }

  @Test
  public void readResolveRekeysEntriesFromDefaultLocaleStore() {
    // Simulates a map persisted by an older version under a Turkish locale: the store key is the
    // Turkish lower-case form "\u0131f" while the KeyValue retains the original "If".
    CaseInsensitiveHashMap<String> map = new CaseInsensitiveHashMap<>();
    map.put("placeholder", "x");
    map.clear();
    map.getStore().put("\u0131f", map.new KeyValue("If", "legacy"));
    assertNull(map.get("if"), "Legacy store is not found before re-keying");

    Object resolved = map.readResolve();

    assertSame(map, resolved);
    assertEquals("legacy", map.get("if"));
    assertEquals("legacy", map.get("IF"));
    assertEquals("legacy", map.get("If"));
    assertFalse(map.getStore().containsKey("\u0131f"));
    assertEquals(1, map.size());
    assertTrue(map.keySetRaw().contains("If"));
  }

  @Test
  public void readResolveCollisionKeepsDeterministicSurvivor() {
    // Legacy store keys "\u0131f" and "if" hold originals "iF" and "If" (as if saved under a
    // Turkish locale). Both fold to "if" under Locale.ROOT; the survivor must be the greatest
    // original key ("iF") whichever way the HashMap iterates.
    CaseInsensitiveHashMap<String> map = new CaseInsensitiveHashMap<>();
    map.getStore().put("\u0131f", map.new KeyValue("iF", "first"));
    map.getStore().put("if", map.new KeyValue("If", "second"));

    map.readResolve();

    assertEquals(1, map.size());
    assertEquals("first", map.get("if"));
    assertTrue(map.keySetRaw().contains("iF"));
  }

  @Test
  public void parserFunctionLookupIgnoresCaseUnderTurkishLocale() throws ParserException {
    Parser parser = new Parser();
    parser.addFunction(
        new AbstractFunction(0, 0, "If") {
          @Override
          public Object childEvaluate(
              Parser p, VariableResolver r, String functionName, List<Object> parameters) {
            return BigDecimal.valueOf(42);
          }
        });

    assertNotNull(parser.getFunction("if"));
    assertNotNull(parser.getFunction("IF"));
    assertNotNull(parser.getFunction("If"));
    assertEquals(
        BigDecimal.valueOf(42), parser.parseExpression("if()").evaluate(new MapVariableResolver()));
    assertEquals(
        BigDecimal.valueOf(42), parser.parseExpression("IF()").evaluate(new MapVariableResolver()));
  }

  @Test
  public void variableResolverIgnoresCaseUnderTurkishLocale() throws ParserException {
    MapVariableResolver vars = new MapVariableResolver();
    vars.setVariable("Index", BigDecimal.TEN);

    assertTrue(vars.containsVariable("INDEX"));
    assertEquals(BigDecimal.TEN, vars.getVariable("index"));
    assertEquals(BigDecimal.TEN, new Parser().parseExpression("INDEX").evaluate(vars));
  }
}
