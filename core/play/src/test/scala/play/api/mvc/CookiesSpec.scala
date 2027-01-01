/*
 * Copyright (C) from 2022 The Play Framework Contributors <https://github.com/playframework>, 2011-2021 Lightbend Inc. <https://www.lightbend.com>
 */

package play.api.mvc

import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.util.Base64
import java.util.Date

import scala.concurrent.duration._
import scala.jdk.CollectionConverters._
import scala.language.postfixOps

import org.specs2.mutable._
import play.api.http.JWTConfiguration
import play.api.http.SecretConfiguration
import play.api.mvc.Cookie.SameSite
import play.core.cookie.encoding.DefaultCookie
import play.core.cookie.encoding.ServerCookieEncoder
import play.core.test._

class CookiesSpec extends Specification {
  sequential

  val Cookies = new DefaultCookieHeaderEncoding()

  "object Cookies#fromCookieHeader" should {
    "create new Cookies instance with cookies" in {
      val originalCookie = Cookie(name = "cookie", value = "value")

      val headerString = Cookies.encodeCookieHeader(Seq(originalCookie))
      val c            = Cookies.fromCookieHeader(Some(headerString))

      c must beAnInstanceOf[Cookies]
    }

    "should create an empty Cookies instance with no header" in withApplication {
      val c = Cookies.fromCookieHeader(None)
      c must beAnInstanceOf[Cookies]
    }
  }

  "trait CookieHeaderEncoding#decodeSetCookieHeader" should {
    "parse empty string without exception " in {
      val decoded = Cookies.decodeSetCookieHeader("")
      decoded must be empty
    }
  }

  "ServerCookieEncoder" should {
    val encoder = ServerCookieEncoder.STRICT

    "properly encode ! character" in {
      val output = encoder.encode("TestCookie", "!")
      output must be_==("TestCookie=!")
    }

    // see #4460 for the gory details
    "properly encode all special characters" in {
      val output = encoder.encode("TestCookie", "!#$%&'()*+-./:<=>?@[]^_`{|}~")
      output must be_==("TestCookie=!#$%&'()*+-./:<=>?@[]^_`{|}~")
    }

    "properly encode field name which starts with $" in {
      val output = encoder.encode("$Test", "Test")
      output must be_==("$Test=Test")
    }

    "properly encode discarded cookies" in {
      val dc = new DefaultCookie("foo", "bar")
      dc.setMaxAge(0)
      val encoded = encoder.encode(dc)
      encoded must_== "foo=bar; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT"
    }
  }

  "trait Cookies#get" should {
    val originalCookie = Cookie(name = "cookie", value = "value")
    def headerString   = Cookies.encodeCookieHeader(Seq(originalCookie))
    def c: Cookies     = Cookies.fromCookieHeader(Some(headerString))

    "get a cookie" in withApplication {
      c.get("cookie") must beSome[Cookie].which { cookie => cookie.name must be_==("cookie") }
    }

    "return none if no cookie" in {
      c.get("no-cookie") must beNone
    }
  }

  "trait Cookies#apply" should {
    val originalCookie = Cookie(name = "cookie", value = "value")
    def headerString   = Cookies.encodeCookieHeader(Seq(originalCookie))
    def c: Cookies     = Cookies.fromCookieHeader(Some(headerString))

    "apply for a cookie" in {
      val cookie = c("cookie")
      cookie.name must be_==("cookie")
    }

    "throw error if no cookie" in {
      {
        c("no-cookie")
      }.must(throwA[RuntimeException](message = "Cookie doesn't exist"))
    }
  }

  "trait Cookies#traversable" should {
    val cookie1 = Cookie(name = "cookie1", value = "value2")
    val cookie2 = Cookie(name = "cookie2", value = "value2")

    "be empty for no cookies" in {
      val c = Cookies.fromCookieHeader(header = None)
      c must be empty
    }

    "contain elements for some cookies" in {
      val headerString = Cookies.encodeCookieHeader(Seq(cookie1, cookie2))
      val c: Cookies   = Cookies.fromCookieHeader(Some(headerString))
      c must contain(allOf(cookie1, cookie2))
    }

    // technically the same as above
    "run a foreach for a cookie" in {
      val headerString = Cookies.encodeCookieHeader(Seq(cookie1))
      val c: Cookies   = Cookies.fromCookieHeader(Some(headerString))

      var myCookie: Cookie = null
      c.foreach { cookie => myCookie = cookie }
      myCookie must beEqualTo(cookie1)
    }
  }

  "object Cookies#decodeSetCookieHeader" should {
    "parse empty string without exception " in {
      val decoded = Cookies.decodeSetCookieHeader("")
      decoded must be empty
    }

    "handle __Host cookies properly" in {
      val decoded = Cookies.decodeSetCookieHeader("__Host-ID=123; Secure; Path=/")
      decoded must contain(Cookie("__Host-ID", "123", secure = true, httpOnly = false, path = "/", partitioned = false))
    }
    "handle __Secure cookies properly" in {
      val decoded = Cookies.decodeSetCookieHeader("__Secure-ID=123; Secure")
      decoded must contain(Cookie("__Secure-ID", "123", secure = true, httpOnly = false, partitioned = false))
    }
    "handle SameSite cookies properly" in {
      val decoded = Cookies.decodeSetCookieHeader("__Secure-ID=123; Secure; SameSite=strict")
      decoded must contain(
        Cookie(
          "__Secure-ID",
          "123",
          secure = true,
          httpOnly = false,
          sameSite = Some(SameSite.Strict),
          partitioned = false
        )
      )
    }
    "handle SameSite=None cookie properly" in {
      val decoded = Cookies.decodeSetCookieHeader("__Secure-ID=123; Secure; SameSite=None")
      decoded must contain(
        Cookie(
          "__Secure-ID",
          "123",
          secure = true,
          httpOnly = false,
          sameSite = Some(SameSite.None),
          partitioned = false
        )
      )
    }
    "handle SameSite=Lax cookie properly" in {
      val decoded = Cookies.decodeSetCookieHeader("__Secure-ID=123; Secure; SameSite=Lax")
      decoded must contain(
        Cookie(
          "__Secure-ID",
          "123",
          secure = true,
          httpOnly = false,
          sameSite = Some(SameSite.Lax),
          partitioned = false
        )
      )
    }
    "handle Partitioned cookie properly" in {
      val decoded = Cookies.decodeSetCookieHeader("foo=bar; Partitioned")
      decoded must contain(
        Cookie("foo", "bar", httpOnly = false, partitioned = true)
      )
    }
    "handle Partitioned cookie properly when mixed with other attributes" in {
      val decoded = Cookies.decodeSetCookieHeader("__Secure-ID=123; Secure; SameSite=Lax; Partitioned")
      decoded must contain(
        Cookie("__Secure-ID", "123", secure = true, httpOnly = false, sameSite = Some(SameSite.Lax), partitioned = true)
      )
    }
  }

  "merging cookies" should {
    "replace old cookies with new cookies of the same name" in {
      val originalRequest        = FakeRequest().withCookies(Cookie("foo", "fooValue1"), Cookie("bar", "barValue2"))
      val requestWithMoreCookies = originalRequest.withCookies(Cookie("foo", "fooValue2"), Cookie("baz", "bazValue"))
      val cookies                = requestWithMoreCookies.cookies
      cookies.toSet must_== Set(
        Cookie("foo", "fooValue2"),
        Cookie("bar", "barValue2"),
        Cookie("baz", "bazValue")
      )
    }
    "return one cookie for each name" in {
      val cookies = FakeRequest()
        .withCookies(
          Cookie("foo", "foo1"),
          Cookie("foo", "foo2"),
          Cookie("bar", "bar"),
          Cookie("baz", "baz")
        )
        .cookies
      cookies.toSet must_== Set(
        Cookie("foo", "foo2"),
        Cookie("bar", "bar"),
        Cookie("baz", "baz")
      )
    }
  }

  class TestJWTCookieDataCodec extends JWTCookieDataCodec {
    val secretConfiguration =
      SecretConfiguration(secret = "vQU@MgnjTohP?w>jpu?X0oqvmz21o[AHP;/rPj?CB><YMFcl?xXfq]6o>1QuNcXU")
    val jwtConfiguration                              = JWTConfiguration()
    protected override def uniqueId(): Option[String] = None
    override val clock                                = java.time.Clock.fixed(Instant.ofEpochMilli(0), ZoneId.of("UTC"))
  }

  private def jwtFormatter(config: JWTConfiguration = JWTConfiguration()) = {
    val base = new TestJWTCookieDataCodec()
    new JWTCookieDataCodec.JWTFormatter(base.secretConfiguration, config, base.clock)
  }

  private def jwtPart(jwt: String, index: Int): String =
    new String(Base64.getUrlDecoder.decode(jwt.split('.')(index)), StandardCharsets.UTF_8)

  private def jwtPayload(jwt: String): String = jwtPart(jwt, 1)

  /** Builds a validly signed token around an arbitrary JSON payload. */
  private def signJwt(json: String): String = {
    import javax.crypto.spec.SecretKeySpec
    val enc    = Base64.getUrlEncoder.withoutPadding()
    val header = enc.encodeToString("""{"alg":"HS256"}""".getBytes(StandardCharsets.UTF_8))
    val body   = enc.encodeToString(json.getBytes(StandardCharsets.UTF_8))
    val mac    = javax.crypto.Mac.getInstance("HmacSHA256")
    mac.init(
      new SecretKeySpec(
        new TestJWTCookieDataCodec().secretConfiguration.secret.getBytes(StandardCharsets.UTF_8),
        "HmacSHA256"
      )
    )
    val signature = enc.encodeToString(mac.doFinal(s"$header.$body".getBytes(StandardCharsets.US_ASCII)))
    s"$header.$body.$signature"
  }

  "trait JWTCookieData" should {
    val codec = new TestJWTCookieDataCodec()

    "encode map to string" in {
      val jwtValue = codec.encode(Map("hello" -> "world"))
      jwtValue must beEqualTo(
        "eyJhbGciOiJIUzI1NiJ9.eyJkYXRhIjp7ImhlbGxvIjoid29ybGQifSwibmJmIjowLCJpYXQiOjB9.D4VQdyi9iyT0zwCNOaIJ1tYTtLZd03dktWbaqP6OkSA"
      )
    }

    "decode string to map" in {
      val jwtValue =
        "eyJhbGciOiJIUzI1NiJ9.eyJkYXRhIjp7ImhlbGxvIjoid29ybGQifSwibmJmIjowLCJpYXQiOjB9.D4VQdyi9iyT0zwCNOaIJ1tYTtLZd03dktWbaqP6OkSA"
      codec.decode(jwtValue) must contain("hello" -> "world")
    }

    "decode empty string to map" in {
      val jwtValue = ""
      codec.decode(jwtValue) must beEmpty
    }

    "encode and decode in a round trip" in {
      val jwtValue = codec.encode(Map("hello" -> "world"))
      codec.decode(jwtValue) must contain("hello" -> "world")
    }

    "return empty map given a bad string" in {
      val jwtValue =
        ".eyJuYmYiOjAsImlhdCI6MCwiZGF0YSI6eyJoZWxsbyI6IndvcmxkIn19.SoN8DSDXnFSK0oZXs6hsP4y_8MQqiWQAPJYiTNfAErM"
      codec.decode(jwtValue) must beEmpty
    }

    "return empty map given a JWT with a bad signatureAlgorithm" in {
      val goodCodec = new TestJWTCookieDataCodec {
        override val jwtConfiguration = JWTConfiguration(signatureAlgorithm = "HS256")
        override val clock            = java.time.Clock.fixed(Instant.ofEpochMilli(0), ZoneId.of("UTC"))
      }

      // alg: "none"
      val badJwt =
        "eyJhbGciOiJub25lIn0.eyJuYmYiOjAsImlhdCI6MCwiZGF0YSI6eyJoZWxsbyI6IndvcmxkIn19.Xv7-BTFyhGvi_NavNvQpvcPf1clHijcei-1EFlSLfLQ"
      goodCodec.decode(badJwt) must beEmpty
    }

    "return empty map given an expired JWT outside of clock skew" in {
      val oldCodec = new TestJWTCookieDataCodec {
        override val jwtConfiguration = JWTConfiguration(expiresAfter = Some(5.seconds))
      }

      val newCodec = new TestJWTCookieDataCodec {
        override val jwtConfiguration = JWTConfiguration(clockSkew = 60.seconds)
        override val clock            = java.time.Clock.fixed(Instant.ofEpochMilli(80000), ZoneId.of("UTC"))
      }

      val oldJwt = oldCodec.encode(Map("hello" -> "world"))
      newCodec.decode(oldJwt) must beEmpty
    }

    "return value given an expired JWT inside of clock skew" in {
      val oldCodec = new TestJWTCookieDataCodec {
        override val jwtConfiguration = JWTConfiguration(expiresAfter = Some(10.seconds))
        override val clock            = java.time.Clock.fixed(Instant.ofEpochMilli(0), ZoneId.of("UTC"))
      }

      val newCodec = new TestJWTCookieDataCodec {
        override val jwtConfiguration = JWTConfiguration(clockSkew = 60.seconds)

        override val clock = java.time.Clock.fixed(Instant.ofEpochMilli(60000), ZoneId.of("UTC"))
      }

      val oldJwt = oldCodec.encode(Map("hello" -> "world"))
      newCodec.decode(oldJwt) must contain("hello" -> "world")
    }

    "return empty map given a not before JWT outside of clock skew" in {
      val oldCodec = new TestJWTCookieDataCodec

      val newCodec = new TestJWTCookieDataCodec {
        override val jwtConfiguration = JWTConfiguration(clockSkew = 60.seconds)
        override val clock            = java.time.Clock.fixed(Instant.ofEpochMilli(80000), ZoneId.of("UTC"))
      }

      val newJwt = newCodec.encode(Map("hello" -> "world"))
      oldCodec.decode(newJwt) must beEmpty
    }

    "return value given a not before JWT inside of clock skew" in {
      val oldCodec = new TestJWTCookieDataCodec {
        override val jwtConfiguration = JWTConfiguration(clockSkew = 60.seconds)
        override val clock            = java.time.Clock.fixed(Instant.ofEpochMilli(0), ZoneId.of("UTC"))
      }

      val newCodec = new TestJWTCookieDataCodec {
        override val jwtConfiguration = JWTConfiguration(clockSkew = 60.seconds)
        override val clock            = java.time.Clock.fixed(Instant.ofEpochMilli(60000), ZoneId.of("UTC"))
      }

      val newJwt = newCodec.encode(Map("hello" -> "world"))
      oldCodec.decode(newJwt) must contain("hello" -> "world")
    }

    "round trip data with special and non ASCII characters" in {
      val data = Map("k\"ey" -> "a\"b\\c/d\ne\tf<g>&h'", "ünï" -> "héllo €😀", "empty" -> "")
      codec.decode(codec.encode(data)) must beEqualTo(data)
    }

    "decode non string values of the data claim to strings" in {
      val jwt = signJwt("""{"data":{"int":1,"double":1.5,"bool":true,"list":["x",1],"obj":{"k":"v"}}}""")
      codec.decode(jwt) must beEqualTo(
        Map("int" -> "1", "double" -> "1.5", "bool" -> "true", "list" -> "[x, 1]", "obj" -> "{k=v}")
      )
    }

    "return an empty map when the data claim is missing" in {
      codec.decode(signJwt("""{"other":{"a":"b"}}""")) must beEmpty
    }

    "return an empty map when the data claim is not an object" in {
      codec.decode(signJwt("""{"data":"a"}""")) must beEmpty
    }
  }

  "JWTFormatter#format" should {
    "write the header with only the algorithm" in {
      jwtPart(jwtFormatter().format(Map("a" -> "b")), 0) must beEqualTo("""{"alg":"HS256"}""")
    }

    "write BMP non ASCII characters as is and supplementary characters as surrogate pair escapes" in {
      val jwt = jwtFormatter().format(Map("data" -> Map("name" -> "héllo €😀").asJava))
      jwtPayload(jwt) must beEqualTo("{\"data\":{\"name\":\"héllo €\\uD83D\\uDE00\"},\"nbf\":0,\"iat\":0}")
    }

    "write numbers, booleans, collections and dates as plain JSON" in {
      val list = java.util.Arrays.asList[AnyRef]("x", Int.box(1))
      val jwt  = jwtFormatter().format(
        scala.collection.immutable.ListMap[String, AnyRef](
          "int"    -> Int.box(1),
          "long"   -> Long.box(12345678901L),
          "double" -> Double.box(1.5),
          "bool"   -> Boolean.box(true),
          "list"   -> list,
          "date"   -> new Date(1500000000123L),
          "empty"  -> new java.util.HashMap[String, AnyRef]()
        )
      )
      jwtPayload(jwt) must beEqualTo(
        """{"int":1,"long":12345678901,"double":1.5,"bool":true,"list":["x",1],"date":1500000000123,"empty":{},"nbf":0,"iat":0}"""
      )
    }

    "write expiration, not before and issued at as seconds since epoch" in {
      val jwt = jwtFormatter(JWTConfiguration(expiresAfter = Some(5.seconds))).format(Map("a" -> "b"))
      jwtPayload(jwt) must beEqualTo("""{"a":"b","exp":5,"nbf":0,"iat":0}""")
    }
  }

  "JWTFormatter#parse" should {
    "return claims with the expected Java types" in {
      val jwt = signJwt(
        """{"str":"s","int":1,"long":12345678901,"big":123456789012345678901234567890,"double":1.5,"bool":true,"null":null,"list":["x",1],"obj":{"k":"v"}}"""
      )
      val claims = jwtFormatter().parse(jwt)
      claims("str") must beEqualTo("s")
      claims("int") must beEqualTo(Int.box(1))
      claims("long") must beEqualTo(Long.box(12345678901L))
      claims("big") must beEqualTo(new java.math.BigInteger("123456789012345678901234567890"))
      claims("double") must beEqualTo(Double.box(1.5))
      claims("bool") must beEqualTo(Boolean.box(true))
      claims.get("null") must beSome(null: AnyRef).or(beNone)
      claims("list") must beEqualTo(java.util.Arrays.asList[AnyRef]("x", Int.box(1)))
      claims("obj") must beEqualTo(java.util.Map.of("k", "v"))
    }

    "read non ASCII characters" in {
      val jwt = signJwt("""{"data":{"name":"héllo €😀"}}""")
      jwtFormatter().parse(jwt)("data") must beEqualTo(java.util.Map.of("name", "héllo €😀"))
    }

    "ignore unknown claims" in {
      val jwt = signJwt("""{"data":{"a":"b"},"unknown":{"x":[1,2,3]}}""")
      jwtFormatter().parse(jwt).keySet must contain(allOf("data", "unknown"))
    }

    "reject a payload that is not a JSON object" in {
      jwtFormatter().parse(signJwt("""["a","b"]""")) must throwA[Exception]
    }

    "reject an invalid JSON payload" in {
      jwtFormatter().parse(signJwt("""{"data":""")) must throwA[Exception]
    }
  }

  "DefaultSessionCookieBaker" should {
    val sessionCookieBaker = new DefaultSessionCookieBaker() {
      override val jwtCodec: JWTCookieDataCodec = new TestJWTCookieDataCodec()
    }

    "decode a signed cookie encoding" in {
      val signedEncoding = "116d8da7c5283e81341db8a0c0fb5f188f9b0277-hello=world"
      sessionCookieBaker.decode(signedEncoding) must contain("hello" -> "world")
    }

    "decode a JWT cookie encoding" in {
      val signedEncoding =
        "eyJhbGciOiJIUzI1NiJ9.eyJkYXRhIjp7ImhlbGxvIjoid29ybGQifSwibmJmIjowLCJpYXQiOjB9.D4VQdyi9iyT0zwCNOaIJ1tYTtLZd03dktWbaqP6OkSA"
      sessionCookieBaker.decode(signedEncoding) must contain("hello" -> "world")
    }

    "decode an empty cookie" in {
      sessionCookieBaker.decode("") must beEmpty
    }

    "decode an empty legacy session" in {
      val signedEncoding = "116d8da7c5283e81341db8a0c0fb5f188f9b0277"
      sessionCookieBaker.decode(signedEncoding) must beEmpty
    }

    "encode to JWT" in {
      val jwtEncoding =
        "eyJhbGciOiJIUzI1NiJ9.eyJkYXRhIjp7ImhlbGxvIjoid29ybGQifSwibmJmIjowLCJpYXQiOjB9.D4VQdyi9iyT0zwCNOaIJ1tYTtLZd03dktWbaqP6OkSA"
      sessionCookieBaker.encode(Map("hello" -> "world")) must beEqualTo(jwtEncoding)
    }
  }

  "LegacySessionCookieBaker" should {
    val legacyCookieBaker = new LegacySessionCookieBaker()

    "encode to a signed string" in {
      val encoding = legacyCookieBaker.encode(Map("hello" -> "world"))

      encoding must beEqualTo("116d8da7c5283e81341db8a0c0fb5f188f9b0277-hello=world")
    }
  }

  "object Cookie.SameSite#parse" should {
    "successfully parse SameSite.None value" in {
      Cookie.SameSite.parse("None") must beSome[SameSite](SameSite.None)
    }

    "successfully parse SameSite.Lax value" in {
      Cookie.SameSite.parse("Lax") must beSome[SameSite](SameSite.Lax)
    }

    "successfully parse SameSite.Strict value" in {
      Cookie.SameSite.parse("Strict") must beSome[SameSite](SameSite.Strict)
    }

    "return Option.None for unknown SameSite value" in {
      Cookie.SameSite.parse("Unknown") must beNone
    }
  }
}
