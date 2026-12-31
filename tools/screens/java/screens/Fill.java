/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package screens;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import jdk.internal.org.objectweb.asm.ClassReader;
import jdk.internal.org.objectweb.asm.ClassVisitor;
import jdk.internal.org.objectweb.asm.ClassWriter;
import jdk.internal.org.objectweb.asm.FieldVisitor;
import jdk.internal.org.objectweb.asm.MethodVisitor;
import jdk.internal.org.objectweb.asm.Opcodes;
import jdk.internal.org.objectweb.asm.Type;

/**
 * Makes an Android that can run on a PC. The methods of android.jar only throw; here they do nothing and return nothing. The
 * classes of the folder shim take the place of the originals and get what they lack from them.
 */
public final class Fill {
    private static final int API = Opcodes.ASM8;
    /** Interfaces with many methods: whoever implements them need not write all of them. */
    private static final Set<String> EASY = Set.of("android/view/ViewParent", "android/view/KeyEvent$Callback");

    public static void main(String[] args) throws Exception {
        // An empty folder gives an Android to compile the shims with.
        Path shims = Path.of(args[1]);
        try (JarFile android = new JarFile(args[0]); ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(Path.of(args[2])))) {
            Set<String> done = new HashSet<>();
            for (var all = android.entries(); all.hasMoreElements(); ) {
                ZipEntry e = all.nextElement();
                String n = e.getName();
                if (!n.endsWith(".class") || n.startsWith("java/") || n.startsWith("javax/") || n.startsWith("org/w3c/") || n.startsWith("org/xml/")) continue;
                done.add(n);
                Path shim = shims.resolve(n);
                try (InputStream in = android.getInputStream(e)) {
                    put(out, n, make(in.readAllBytes(), Files.exists(shim) ? Files.readAllBytes(shim) : null, shims));
                }
            }
            try (var files = Files.walk(shims)) {
                for (Path f : (Iterable<Path>) files.filter(Files::isRegularFile)::iterator) {
                    String n = shims.relativize(f).toString().replace('\\', '/');
                    if (!done.contains(n)) put(out, n, Files.readAllBytes(f));
                }
            }
        }
    }

    private static void put(OutputStream out, String name, byte[] b) throws Exception {
        ((ZipOutputStream) out).putNextEntry(new ZipEntry(name));
        out.write(b);
    }

    /** android.jar only names the constants of an enum. */
    private static byte[] constants(byte[] original) {
        ClassWriter w = new ClassWriter(0);
        List<String> names = new ArrayList<>();
        new ClassReader(original).accept(new ClassVisitor(API, w) {
            private String type;

            @Override
            public void visit(int version, int access, String name, String signature, String parent, String[] faces) {
                type = name;
                super.visit(version, access & ~Opcodes.ACC_ABSTRACT, name, signature, parent, faces);
            }

            @Override
            public FieldVisitor visitField(int access, String name, String d, String s, Object v) {
                if ((access & Opcodes.ACC_ENUM) != 0) names.add(name);
                return super.visitField(access, name, d, s, v);
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String d, String s, String[] e) {
                return null;
            }

            @Override
            public void visitEnd() {
                String all = "[L" + type + ";";
                super.visitField(Opcodes.ACC_STATIC, "$ALL", all, null, null);
                MethodVisitor m = super.visitMethod(Opcodes.ACC_PRIVATE, "<init>", "(Ljava/lang/String;I)V", null, null);
                m.visitCode();
                m.visitVarInsn(Opcodes.ALOAD, 0);
                m.visitVarInsn(Opcodes.ALOAD, 1);
                m.visitVarInsn(Opcodes.ILOAD, 2);
                m.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Enum", "<init>", "(Ljava/lang/String;I)V", false);
                m.visitInsn(Opcodes.RETURN);
                m.visitMaxs(3, 3);
                m.visitEnd();
                m = super.visitMethod(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
                m.visitCode();
                m.visitIntInsn(Opcodes.SIPUSH, names.size());
                m.visitTypeInsn(Opcodes.ANEWARRAY, type);
                for (int i = 0; i < names.size(); i++) {
                    m.visitInsn(Opcodes.DUP);
                    m.visitIntInsn(Opcodes.SIPUSH, i);
                    m.visitTypeInsn(Opcodes.NEW, type);
                    m.visitInsn(Opcodes.DUP);
                    m.visitLdcInsn(names.get(i));
                    m.visitIntInsn(Opcodes.SIPUSH, i);
                    m.visitMethodInsn(Opcodes.INVOKESPECIAL, type, "<init>", "(Ljava/lang/String;I)V", false);
                    m.visitInsn(Opcodes.DUP);
                    m.visitFieldInsn(Opcodes.PUTSTATIC, type, names.get(i), "L" + type + ";");
                    m.visitInsn(Opcodes.AASTORE);
                }
                m.visitFieldInsn(Opcodes.PUTSTATIC, type, "$ALL", all);
                m.visitInsn(Opcodes.RETURN);
                m.visitMaxs(8, 0);
                m.visitEnd();
                m = super.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "values", "()" + all, null, null);
                m.visitCode();
                m.visitFieldInsn(Opcodes.GETSTATIC, type, "$ALL", all);
                m.visitInsn(Opcodes.ARETURN);
                m.visitMaxs(1, 0);
                m.visitEnd();
                super.visitEnd();
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return w.toByteArray();
    }

    private static Path parent(byte[] c, Path shims) {
        return shims.resolve(new ClassReader(c).getSuperName() + ".class");
    }

    private static byte[] make(byte[] original, byte[] shim, Path shims) throws Exception {
        if (shim == null && "java/lang/Enum".equals(new ClassReader(original).getSuperName())) return constants(original);
        ClassWriter w = new ClassWriter(0);
        Set<String> has = new HashSet<>();
        if (shim != null) {
            // What a shim gets from its parent must not be hidden by a method that does nothing.
            for (Path p = parent(shim, shims); Files.exists(p); p = parent(Files.readAllBytes(p), shims)) {
                new ClassReader(Files.readAllBytes(p)).accept(new ClassVisitor(API) {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String d, String s, String[] e) {
                        if (!name.startsWith("<") && (access & Opcodes.ACC_ABSTRACT) == 0) has.add(name + d);
                        return null;
                    }
                }, 0);
            }
            new ClassReader(shim).accept(new ClassVisitor(API, w) {
                @Override
                public void visit(int version, int access, String name, String signature, String parent, String[] faces) {
                    super.visit(version, access & ~Opcodes.ACC_FINAL, name, signature, parent, faces);
                }

                @Override
                public MethodVisitor visitMethod(int access, String name, String d, String s, String[] e) {
                    has.add(name + d);
                    return super.visitMethod(access, name, d, s, e);
                }

                @Override
                public FieldVisitor visitField(int access, String name, String d, String s, Object v) {
                    has.add(name);
                    return super.visitField(access, name, d, s, v);
                }

                @Override
                public void visitEnd() {
                }
            }, 0);
        }
        boolean otherParent = shim != null
                && !new ClassReader(shim).getSuperName().equals(new ClassReader(original).getSuperName());
        new ClassReader(original).accept(new ClassVisitor(API, w) {
            private boolean face;

            @Override
            public void visit(int version, int access, String name, String signature, String parent, String[] faces) {
                face = (access & Opcodes.ACC_INTERFACE) != 0 && !EASY.contains(name);
                int open = Opcodes.ACC_FINAL | ((access & Opcodes.ACC_INTERFACE) != 0 ? 0 : Opcodes.ACC_ABSTRACT);
                if (shim == null) super.visit(version, access & ~open, name, signature, parent, faces);
            }

            @Override
            public void visitInnerClass(String a, String b, String c, int access) {
                if (shim == null) super.visitInnerClass(a, b, c, access);
            }

            @Override
            public void visitSource(String a, String b) {
            }

            @Override
            public void visitNestHost(String a) {
                if (shim == null) super.visitNestHost(a);
            }

            @Override
            public void visitNestMember(String a) {
                if (shim == null) super.visitNestMember(a);
            }

            @Override
            public void visitOuterClass(String a, String b, String c) {
                if (shim == null) super.visitOuterClass(a, b, c);
            }

            @Override
            public FieldVisitor visitField(int access, String name, String d, String s, Object v) {
                return has.contains(name) ? null : super.visitField(access, name, d, s, v);
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String d, String s, String[] e) {
                if (has.contains(name + d)) return null;
                if (otherParent && name.equals("<init>")) return null;
                MethodVisitor to;
                boolean open = (access & Opcodes.ACC_ABSTRACT) != 0;
                // Nobody has to write an empty class for each abstract one.
                if (open && !face || (access & Opcodes.ACC_NATIVE) != 0) {
                    to = super.visitMethod(access & ~Opcodes.ACC_ABSTRACT & ~Opcodes.ACC_NATIVE, name, d, s, e);
                    Nothing n = new Nothing(to, name, d);
                    n.visitCode();
                    n.visitMaxs(0, 0);
                    n.visitEnd();
                    return null;
                }
                if (name.equals("<clinit>") && shim != null) return null;
                // The others can make objects of a class that Android keeps for itself.
                int seen = access & ~Opcodes.ACC_FINAL;
                to = super.visitMethod(seen, name, d, s, e);
                if (open) return to;
                if (name.equals("<clinit>")) return to;
                return new Nothing(to, name, d);
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return w.toByteArray();
    }

    /** Keeps the call of the parent in a constructor, and returns zero, false or null. */
    private static final class Nothing extends MethodVisitor {
        private final MethodVisitor to;
        private final String name;
        private final String d;
        private boolean called;

        Nothing(MethodVisitor to, String name, String d) {
            super(API);
            this.to = to;
            this.name = name;
            this.d = d;
        }

        private boolean keep() {
            return name.equals("<init>") && !called;
        }

        @Override
        public void visitCode() {
            to.visitCode();
        }

        @Override
        public void visitInsn(int o) {
            if (keep()) to.visitInsn(o);
        }

        @Override
        public void visitVarInsn(int o, int v) {
            if (keep()) to.visitVarInsn(o, v);
        }

        @Override
        public void visitIntInsn(int o, int v) {
            if (keep()) to.visitIntInsn(o, v);
        }

        @Override
        public void visitTypeInsn(int o, String t) {
            if (keep()) to.visitTypeInsn(o, t);
        }

        @Override
        public void visitLdcInsn(Object v) {
            if (keep()) to.visitLdcInsn(v);
        }

        @Override
        public void visitFieldInsn(int o, String a, String b, String c) {
            if (keep()) to.visitFieldInsn(o, a, b, c);
        }

        @Override
        public void visitMethodInsn(int o, String a, String b, String c, boolean face) {
            if (!keep()) return;
            to.visitMethodInsn(o, a, b, c, face);
            called = o == Opcodes.INVOKESPECIAL && b.equals("<init>");
        }

        @Override
        public void visitMaxs(int stack, int locals) {
            Type back = Type.getReturnType(d);
            switch (back.getSort()) {
                case Type.VOID: to.visitInsn(Opcodes.RETURN); break;
                case Type.LONG: to.visitInsn(Opcodes.LCONST_0); to.visitInsn(Opcodes.LRETURN); break;
                case Type.FLOAT: to.visitInsn(Opcodes.FCONST_0); to.visitInsn(Opcodes.FRETURN); break;
                case Type.DOUBLE: to.visitInsn(Opcodes.DCONST_0); to.visitInsn(Opcodes.DRETURN); break;
                case Type.ARRAY:
                case Type.OBJECT: to.visitInsn(Opcodes.ACONST_NULL); to.visitInsn(Opcodes.ARETURN); break;
                default: to.visitInsn(Opcodes.ICONST_0); to.visitInsn(Opcodes.IRETURN);
            }
            to.visitMaxs(Math.max(2, stack), Math.max(locals, Type.getArgumentsAndReturnSizes(d) >> 2));
        }

        @Override
        public void visitEnd() {
            to.visitEnd();
        }
    }
}
