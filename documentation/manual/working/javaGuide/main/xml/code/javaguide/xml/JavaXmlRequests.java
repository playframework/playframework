/*
 * Copyright (C) from 2022 The Play Framework Contributors <https://github.com/playframework>, 2011-2021 Lightbend Inc. <https://www.lightbend.com>
 */

package javaguide.xml;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import play.libs.XML;
import play.libs.XPath;
import play.mvc.BodyParser;
import play.mvc.Controller;
import play.mvc.Http;
import play.mvc.Result;

public class JavaXmlRequests extends Controller {
  // #xml-hello
  public Result sayHello(Http.Request request) {
    Document dom = request.body().asXml();
    if (dom == null) {
      return badRequest("Expecting Xml data");
    } else {
      String name = XPath.selectText("//name", dom);
      if (name.isEmpty()) {
        return badRequest("Missing parameter [name]");
      } else {
        return ok("Hello " + name);
      }
    }
  }

  // #xml-hello

  // #xml-hello-bodyparser
  @BodyParser.Of(BodyParser.Xml.class)
  public Result sayHelloBP(Http.Request request) {
    Document dom = request.body().asXml();
    if (dom == null) {
      return badRequest("Expecting Xml data");
    } else {
      String name = XPath.selectText("//name", dom);
      if (name.isEmpty()) {
        return badRequest("Missing parameter [name]");
      } else {
        return ok("Hello " + name);
      }
    }
  }

  // #xml-hello-bodyparser

  @Test
  public void selectTextWithinAnElement() {
    // #xpath-context
    Document dom =
        XML.fromString("<users><user><name>Ada</name></user><user><name>Lin</name></user></users>");
    Node user = XPath.selectNode("/users/user[2]", dom);
    String first = XPath.selectText("//name", user); // "Ada"
    String selected = XPath.selectText(".//name", user); // "Lin"
    // #xpath-context

    assertThat(first).isEqualTo("Ada");
    assertThat(selected).isEqualTo("Lin");
    assertThat(XPath.selectText(".//missing", user)).isEmpty();
  }

  // #xml-reply
  @BodyParser.Of(BodyParser.Xml.class)
  public Result replyHello(Http.Request request) {
    Document dom = request.body().asXml();
    if (dom == null) {
      return badRequest("Expecting Xml data");
    } else {
      String name = XPath.selectText("//name", dom);
      if (name.isEmpty()) {
        return badRequest("<message status=\"KO\">Missing parameter [name]</message>")
            .as("application/xml; charset=utf-8");
      } else {
        String escapedName = play.twirl.api.XmlFormat.escape(name).body();
        return ok("<message status=\"OK\">Hello " + escapedName + "</message>")
            .as("application/xml; charset=utf-8");
      }
    }
  }
  // #xml-reply
}
