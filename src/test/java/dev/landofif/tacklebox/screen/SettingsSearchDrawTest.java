package dev.landofif.tacklebox.screen;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The settings screen draws everything by hand and never calls {@code super.render}, so its search field is only
 * drawn if {@code drawSearch} renders it. Without that, typing filters the settings but the text never shows.
 * Tests can't open a screen, so this reads the compiled method.
 */
class SettingsSearchDrawTest {
    private static MethodNode method(String name) throws Exception {
        ClassNode node = new ClassNode();
        try (InputStream in = SettingsScreen.class.getClassLoader().getResourceAsStream("dev/landofif/tacklebox/screen/SettingsScreen.class")) {
            assertNotNull(in, "SettingsScreen.class");
            new ClassReader(in).accept(node, 0);
        }
        return node.methods.stream().filter(m -> m.name.equals(name)).findFirst().orElseThrow(() -> new AssertionError(name));
    }

    @Test
    void drawSearchRendersTheSearchField() throws Exception {
        boolean renders = false;
        for (AbstractInsnNode insn : method("drawSearch").instructions) {
            if (insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKEVIRTUAL && call.name.equals("render")
                    && call.desc.equals("(Lnet/minecraft/client/gui/DrawContext;IIF)V")) {
                renders = true;
            }
        }
        assertTrue(renders, "drawSearch paints the pill but never renders the search field, so typed text is invisible");
    }
}
