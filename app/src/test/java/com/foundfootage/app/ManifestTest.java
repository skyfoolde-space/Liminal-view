package com.foundfootage.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.Before;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

public class ManifestTest {
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";
    private Document manifest;

    @Before
    public void readSourceManifest() throws Exception {
        File source = new File("src/main/AndroidManifest.xml");
        assertTrue("Missing app manifest", source.isFile());
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        manifest = factory.newDocumentBuilder().parse(source);
    }

    @Test
    public void onlyCameraAndMicrophoneAreRequested() {
        NodeList permissions = manifest.getElementsByTagName("uses-permission");
        java.util.Set<String> actual = new java.util.HashSet<>();
        for (int i = 0; i < permissions.getLength(); i++) {
            actual.add(((Element) permissions.item(i)).getAttributeNS(ANDROID, "name"));
        }
        assertEquals(java.util.Set.of("android.permission.CAMERA", "android.permission.RECORD_AUDIO"), actual);
        assertEquals("false", ((Element) manifest.getElementsByTagName("application").item(0))
                .getAttributeNS(ANDROID, "allowBackup"));
        for (String tag : new String[] {"uses-permission-sdk-23", "uses-permission-sdk-m"}) {
            assertEquals(tag, 0, manifest.getElementsByTagName(tag).getLength());
        }
    }

    @Test
    public void privateStorageIsExcludedFromCloudBackupAndTransfer() throws Exception {
        Element application = (Element) manifest.getElementsByTagName("application").item(0);
        assertEquals("false", application.getAttributeNS(ANDROID, "fullBackupContent"));
        assertEquals("@xml/storage_rules", application.getAttributeNS(ANDROID, "dataExtractionRules"));
        Document rules = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new File("src/main/res/xml/storage_rules.xml"));
        for (String category : new String[]{"cloud-backup", "device-transfer"}) {
            Element scope = (Element) rules.getElementsByTagName(category).item(0);
            NodeList excluded = scope.getElementsByTagName("exclude");
            java.util.Set<String> domains = new java.util.HashSet<>();
            for (int i = 0; i < excluded.getLength(); i++) {
                Element item = (Element) excluded.item(i);
                if (".".equals(item.getAttribute("path"))) domains.add(item.getAttribute("domain"));
            }
            assertTrue(domains.containsAll(java.util.Set.of("file", "sharedpref", "database", "root")));
        }
    }

    @Test
    public void mainActivityIsExportedToLauncher() {
        NodeList activities = manifest.getElementsByTagName("activity");
        for (int i = 0; i < activities.getLength(); i++) {
            Element activity = (Element) activities.item(i);
            String name = activity.getAttributeNS(ANDROID, "name");
            if (!name.equals(".MainActivity") && !name.equals("com.foundfootage.app.MainActivity")) {
                continue;
            }
            assertEquals("true", activity.getAttributeNS(ANDROID, "exported"));
            NodeList filters = activity.getElementsByTagName("intent-filter");
            for (int j = 0; j < filters.getLength(); j++) {
                Element filter = (Element) filters.item(j);
                if (contains(filter, "action", "android.intent.action.MAIN")
                        && contains(filter, "category", "android.intent.category.LAUNCHER")) {
                    return;
                }
            }
        }
        org.junit.Assert.fail("Missing launcher filter on MainActivity");
    }

    private static boolean contains(Element filter, String tag, String name) {
        NodeList entries = filter.getElementsByTagName(tag);
        for (int i = 0; i < entries.getLength(); i++) {
            if (name.equals(((Element) entries.item(i)).getAttributeNS(ANDROID, "name"))) {
                return true;
            }
        }
        return false;
    }
}
