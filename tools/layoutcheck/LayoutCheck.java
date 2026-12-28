import java.io.File;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

/**
 * The check RemoteViews itself performs when a launcher inflates a widget layout.
 *
 * RemoteViews implements LayoutInflater.Filter and its onLoadClass allows a view only when the
 * class carries @RemoteViews.RemoteView. A layout element that fails it throws
 * "Class not allowed to be inflated <name>" and the launcher draws
 * "An error occurred when loading widget". So: every element of every widget layout is resolved
 * against the framework jar and asked the same question.
 *
 * Usage: java -cp "<android-all.jar>:<deps>" LayoutCheck res/layout/widget_4x1.xml ...
 */
public class LayoutCheck {
  private static Class<?> ann;
  private static int blocked = 0, total = 0;

  public static void main(String[] args) throws Exception {
    ann = Class.forName("android.widget.RemoteViews$RemoteView", false, LayoutCheck.class.getClassLoader());
    for (String path : args) {
      System.out.println("== " + path);
      Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new File(path));
      walk(doc.getDocumentElement(), "");
    }
    System.out.println(blocked == 0
      ? "RESULT OK: all " + total + " elements can be inflated by RemoteViews"
      : "RESULT FAIL: " + blocked + " of " + total + " elements are not allowed by RemoteViews");
    if (blocked != 0) System.exit(1);
  }

  /** A bare tag is a widget unless the framework only has it in view, as with View and ViewStub. */
  private static Class<?> resolve(String tag) throws ClassNotFoundException {
    if (tag.contains(".")) return Class.forName(tag, false, LayoutCheck.class.getClassLoader());
    try {
      return Class.forName("android.widget." + tag, false, LayoutCheck.class.getClassLoader());
    } catch (ClassNotFoundException e) {
      return Class.forName("android.view." + tag, false, LayoutCheck.class.getClassLoader());
    }
  }

  private static void walk(Element e, String indent) {
    String tag = e.getTagName();
    total++;
    String verdict;
    try {
      Class<?> c = resolve(tag);
      boolean ok = c.isAnnotationPresent((Class) ann);
      verdict = ok ? "ALLOWED" : "BLOCKED";
      if (!ok) blocked++;
    } catch (Throwable t) {
      verdict = "BLOCKED (not a framework class)";
      blocked++;
    }
    String id = e.getAttribute("android:id");
    System.out.println("  " + indent + verdict + "  " + tag + (id.isEmpty() ? "" : "  " + id));
    for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling()) {
      if (n instanceof Element) walk((Element) n, indent + "  ");
    }
  }
}
