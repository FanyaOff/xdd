package net.minecraft.network.codec;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonSyntaxException;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.IdMap;
import net.minecraft.core.Registry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.EndTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.Utf8String;
import net.minecraft.network.VarInt;
import net.minecraft.network.VarLong;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ARGB;
import net.minecraft.util.LenientJsonParser;
import net.minecraft.util.Mth;
import org.joml.Quaternionfc;
import org.joml.Vector3fc;

public interface ByteBufCodecs {
  public static final int MAX_INITIAL_COLLECTION_SIZE = 65536;
  
  public static final StreamCodec<ByteBuf, Boolean> BOOL = new StreamCodec<>() {
      public Boolean decode(ByteBuf input) {
        return input.readBoolean();
      }
      
      public void encode(ByteBuf output, Boolean value) {
        output.writeBoolean(value.booleanValue());
      }
    };
  
  public static final StreamCodec<ByteBuf, Byte> BYTE = new StreamCodec<>() {
      public Byte decode(ByteBuf input) {
        return input.readByte();
      }
      
      public void encode(ByteBuf output, Byte value) {
        output.writeByte(value.byteValue());
      }
    };
  
  public static final StreamCodec<ByteBuf, Float> ROTATION_BYTE = BYTE.map(Mth::unpackDegrees, Mth::packDegrees);
  
  public static final StreamCodec<ByteBuf, Short> SHORT = new StreamCodec<>() {
      public Short decode(ByteBuf input) {
        return input.readShort();
      }
      
      public void encode(ByteBuf output, Short value) {
        output.writeShort(value.shortValue());
      }
    };
  
  public static final StreamCodec<ByteBuf, Integer> UNSIGNED_SHORT = new StreamCodec<>() {
      public Integer decode(ByteBuf input) {
        return input.readUnsignedShort();
      }
      
      public void encode(ByteBuf output, Integer value) {
        output.writeShort(value.intValue());
      }
    };
  
  public static final StreamCodec<ByteBuf, Integer> INT = new StreamCodec<>() {
      public Integer decode(ByteBuf input) {
        return input.readInt();
      }
      
      public void encode(ByteBuf output, Integer value) {
        output.writeInt(value.intValue());
      }
    };
  
  public static final StreamCodec<ByteBuf, Integer> VAR_INT = new StreamCodec<>() {
      public Integer decode(ByteBuf input) {
        return VarInt.read(input);
      }
      
      public void encode(ByteBuf output, Integer value) {
        VarInt.write(output, value.intValue());
      }
    };
  
  public static final StreamCodec<ByteBuf, OptionalInt> OPTIONAL_VAR_INT = VAR_INT.map(i -> 
      (i == 0) ? OptionalInt.empty() : OptionalInt.of(i - 1), o -> 
      o.isPresent() ? (o.getAsInt() + 1) : 0);
  
  public static final StreamCodec<ByteBuf, Long> LONG = new StreamCodec<>() {
      public Long decode(ByteBuf input) {
        return input.readLong();
      }
      
      public void encode(ByteBuf output, Long value) {
        output.writeLong(value.longValue());
      }
    };
  
  public static final StreamCodec<ByteBuf, Long> VAR_LONG = new StreamCodec<>() {
      public Long decode(ByteBuf input) {
        return VarLong.read(input);
      }
      
      public void encode(ByteBuf output, Long value) {
        VarLong.write(output, value.longValue());
      }
    };
  
  public static final StreamCodec<ByteBuf, Float> FLOAT = new StreamCodec<>() {
      public Float decode(ByteBuf input) {
        return input.readFloat();
      }
      
      public void encode(ByteBuf output, Float value) {
        output.writeFloat(value.floatValue());
      }
    };
  
  public static final StreamCodec<ByteBuf, Double> DOUBLE = new StreamCodec<>() {
      public Double decode(ByteBuf input) {
        return input.readDouble();
      }
      
      public void encode(ByteBuf output, Double value) {
        output.writeDouble(value.doubleValue());
      }
    };
  
  static StreamCodec<ByteBuf, byte[]> byteArray(final int maxSize) {
    return new StreamCodec<>() {
        public byte[] decode(ByteBuf input) {
          return FriendlyByteBuf.readByteArray(input, maxSize);
        }
        
        public void encode(ByteBuf output, byte[] value) {
          if (value.length > maxSize)
            throw new EncoderException("ByteArray with size " + value.length + " is bigger than allowed " + maxSize); 
          FriendlyByteBuf.writeByteArray(output, value);
        }
      };
  }
  
  public static final StreamCodec<ByteBuf, byte[]> BYTE_ARRAY = new StreamCodec<>() {
      public byte[] decode(ByteBuf input) {
        return FriendlyByteBuf.readByteArray(input);
      }
      
      public void encode(ByteBuf output, byte[] value) {
        FriendlyByteBuf.writeByteArray(output, value);
      }
    };
  
  public static final StreamCodec<ByteBuf, long[]> LONG_ARRAY = new StreamCodec<>() {
      public long[] decode(ByteBuf input) {
        return FriendlyByteBuf.readLongArray(input);
      }
      
      public void encode(ByteBuf output, long[] value) {
        FriendlyByteBuf.writeLongArray(output, value);
      }
    };
  
  static StreamCodec<ByteBuf, String> stringUtf8(final int maxStringLength) {
    return new StreamCodec<>() {
        public String decode(ByteBuf input) {
          return Utf8String.read(input, maxStringLength);
        }
        
        public void encode(ByteBuf output, String value) {
          Utf8String.write(output, value, maxStringLength);
        }
      };
  }
  
  public static final StreamCodec<ByteBuf, String> STRING_UTF8 = stringUtf8(32767);
  
  static StreamCodec<ByteBuf, Optional<Tag>> optionalTagCodec(final Supplier<NbtAccounter> accounter) {
    return new StreamCodec<>() {
        public Optional<Tag> decode(ByteBuf input) {
          return Optional.ofNullable(FriendlyByteBuf.readNbt(input, (NbtAccounter)accounter.get()));
        }
        
        public void encode(ByteBuf output, Optional<Tag> value) {
          FriendlyByteBuf.writeNbt(output, value.orElse(null));
        }
      };
  }
  
  static StreamCodec<ByteBuf, Tag> tagCodec(final Supplier<NbtAccounter> accounter) {
    return new StreamCodec<>() {
        public Tag decode(ByteBuf input) {
          Tag result = FriendlyByteBuf.readNbt(input, (NbtAccounter)accounter.get());
          if (result == null)
            throw new DecoderException("Expected non-null compound tag"); 
          return result;
        }
        
        public void encode(ByteBuf output, Tag value) {
          if (value == EndTag.INSTANCE)
            throw new EncoderException("Expected non-null compound tag"); 
          FriendlyByteBuf.writeNbt(output, value);
        }
      };
  }
  
  public static final StreamCodec<ByteBuf, Tag> TAG = tagCodec(NbtAccounter::defaultQuota);
  
  public static final StreamCodec<ByteBuf, Tag> TRUSTED_TAG = tagCodec(NbtAccounter::unlimitedHeap);
  
  static StreamCodec<ByteBuf, CompoundTag> compoundTagCodec(Supplier<NbtAccounter> accounter) {
    return tagCodec(accounter)
      .map(tag -> {
          if (tag instanceof CompoundTag) {
            CompoundTag compoundTag = (CompoundTag)tag;
            return compoundTag;
          } 
          throw new DecoderException("Not a compound tag: " + String.valueOf(tag));
        }, compoundTag -> compoundTag);
  }
  
  public static final StreamCodec<ByteBuf, CompoundTag> COMPOUND_TAG = compoundTagCodec(NbtAccounter::defaultQuota);
  
  public static final StreamCodec<ByteBuf, CompoundTag> TRUSTED_COMPOUND_TAG = compoundTagCodec(NbtAccounter::unlimitedHeap);
  
  static <T> StreamCodec<ByteBuf, T> fromCodecTrusted(Codec<T> codec) {
    return fromCodec(codec, NbtAccounter::unlimitedHeap);
  }
  
  static <T> StreamCodec<ByteBuf, T> fromCodec(Codec<T> codec) {
    return fromCodec(codec, NbtAccounter::defaultQuota);
  }
  
  static <T, B extends ByteBuf, V> StreamCodec.CodecOperation<B, T, V> fromCodec(final DynamicOps<T> ops, final Codec<V> codec) {
    return original -> new StreamCodec<>() {
        public V decode(B input) {
          T payload = original.decode(input);
          return codec.parse(ops, payload).getOrThrow(msg -> new DecoderException("Failed to decode: " + msg + " " + String.valueOf(payload)));
        }
        
        public void encode(B output, V value) {
          T payload = (T)codec.encodeStart(ops, value).getOrThrow(msg -> new EncoderException("Failed to encode: " + msg + " " + String.valueOf(value)));
          original.encode(output, payload);
        }
      };
  }
  
  static <T> StreamCodec<ByteBuf, T> fromCodec(Codec<T> codec, Supplier<NbtAccounter> accounter) {
    return tagCodec(accounter).apply(fromCodec(NbtOps.INSTANCE, codec));
  }
  
  static <T> StreamCodec<RegistryFriendlyByteBuf, T> fromCodecWithRegistriesTrusted(Codec<T> codec) {
    return fromCodecWithRegistries(codec, NbtAccounter::unlimitedHeap);
  }
  
  static <T> StreamCodec<RegistryFriendlyByteBuf, T> fromCodecWithRegistries(Codec<T> codec) {
    return fromCodecWithRegistries(codec, NbtAccounter::defaultQuota);
  }
  
  static <T> StreamCodec<RegistryFriendlyByteBuf, T> fromCodecWithRegistries(final Codec<T> codec, Supplier<NbtAccounter> accounter) {
    final StreamCodec<ByteBuf, Tag> tagCodec = tagCodec(accounter);
    return new StreamCodec<>() {
        public T decode(RegistryFriendlyByteBuf input) {
          Tag tag = tagCodec.decode(input);
          RegistryOps<Tag> ops = input.registryAccess().createSerializationContext(NbtOps.INSTANCE);
          return (T)codec.parse(ops, tag).getOrThrow(msg -> new DecoderException("Failed to decode: " + msg + " " + String.valueOf(tag)));
        }
        
        public void encode(RegistryFriendlyByteBuf output, T value) {
          RegistryOps<Tag> ops = output.registryAccess().createSerializationContext(NbtOps.INSTANCE);
          Tag tag = (Tag)codec.encodeStart(ops, value).getOrThrow(msg -> new EncoderException("Failed to encode: " + msg + " " + String.valueOf(value)));
          tagCodec.encode(output, tag);
        }
      };
  }
  
  public static final StreamCodec<ByteBuf, Optional<CompoundTag>> OPTIONAL_COMPOUND_TAG = new StreamCodec<>() {
      public Optional<CompoundTag> decode(ByteBuf input) {
        return Optional.ofNullable(FriendlyByteBuf.readNbt(input));
      }
      
      public void encode(ByteBuf output, Optional<CompoundTag> value) {
        FriendlyByteBuf.writeNbt(output, value.orElse(null));
      }
    };
  
  public static final StreamCodec<ByteBuf, Vector3fc> VECTOR3F = new StreamCodec<>() {
      public Vector3fc decode(ByteBuf input) {
        return (Vector3fc)FriendlyByteBuf.readVector3f(input);
      }
      
      public void encode(ByteBuf output, Vector3fc value) {
        FriendlyByteBuf.writeVector3f(output, value);
      }
    };
  
  public static final StreamCodec<ByteBuf, Quaternionfc> QUATERNIONF = new StreamCodec<>() {
      public Quaternionfc decode(ByteBuf input) {
        return (Quaternionfc)FriendlyByteBuf.readQuaternion(input);
      }
      
      public void encode(ByteBuf output, Quaternionfc value) {
        FriendlyByteBuf.writeQuaternion(output, value);
      }
    };
  
  public static final StreamCodec<ByteBuf, Integer> CONTAINER_ID = new StreamCodec<>() {
      public Integer decode(ByteBuf input) {
        return FriendlyByteBuf.readContainerId(input);
      }
      
      public void encode(ByteBuf output, Integer value) {
        FriendlyByteBuf.writeContainerId(output, value.intValue());
      }
    };
  
  static <B extends ByteBuf, V> StreamCodec<B, Optional<V>> optional(final StreamCodec<? super B, V> original) {
    return new StreamCodec<>() {
        public Optional<V> decode(B input) {
          if (input.readBoolean())
            return Optional.of(original.decode(input)); 
          return Optional.empty();
        }
        
        public void encode(B output, Optional<V> value) {
          if (value.isPresent()) {
            output.writeBoolean(true);
            original.encode(output, value.get());
          } else {
            output.writeBoolean(false);
          } 
        }
      };
  }
  
  static int readCount(ByteBuf input, int maxSize) {
    int count = VarInt.read(input);
    if (count > maxSize)
      throw new DecoderException("" + count + " elements exceeded max size of: " + count); 
    return count;
  }
  
  static void writeCount(ByteBuf output, int count, int maxSize) {
    if (count > maxSize)
      throw new EncoderException("" + count + " elements exceeded max size of: " + count); 
    VarInt.write(output, count);
  }
  
  static <B extends ByteBuf, V, C extends Collection<V>> StreamCodec<B, C> collection(IntFunction<C> constructor, StreamCodec<? super B, V> elementCodec) {
    return collection(constructor, elementCodec, Integer.MAX_VALUE);
  }
  
  static <B extends ByteBuf, V, C extends Collection<V>> StreamCodec<B, C> collection(final IntFunction<C> constructor, final StreamCodec<? super B, V> elementCodec, final int maxSize) {
    return new StreamCodec<>() {
        public C decode(B input) {
          int count = ByteBufCodecs.readCount((ByteBuf)input, maxSize);
          Collection collection = constructor.apply(Math.min(count, 65536));
          for (int i = 0; i < count; i++)
            collection.add(elementCodec.decode(input)); 
          return (C)collection;
        }
        
        public void encode(B output, C value) {
          ByteBufCodecs.writeCount((ByteBuf)output, value.size(), maxSize);
          for (V element : value)
            elementCodec.encode(output, element); 
        }
      };
  }
  
  static <B extends ByteBuf, V, C extends Collection<V>> StreamCodec.CodecOperation<B, V, C> collection(IntFunction<C> constructor) {
    return original -> collection(constructor, original);
  }
  
  static <B extends ByteBuf, V> StreamCodec.CodecOperation<B, V, List<V>> list() {
    return original -> collection(ArrayList::new, original);
  }
  
  static <B extends ByteBuf, V> StreamCodec.CodecOperation<B, V, List<V>> list(int maxSize) {
    return original -> collection(ArrayList::new, original, maxSize);
  }
  
  static <B extends ByteBuf, K, V, M extends Map<K, V>> StreamCodec<B, M> map(IntFunction<? extends M> constructor, StreamCodec<? super B, K> keyCodec, StreamCodec<? super B, V> valueCodec) {
    return map(constructor, keyCodec, valueCodec, Integer.MAX_VALUE);
  }
  
  static <B extends ByteBuf, K, V, M extends Map<K, V>> StreamCodec<B, M> map(final IntFunction<? extends M> constructor, final StreamCodec<? super B, K> keyCodec, final StreamCodec<? super B, V> valueCodec, final int maxSize) {
    return new StreamCodec<>() {
        public void encode(B output, M map) {
          ByteBufCodecs.writeCount((ByteBuf)output, map.size(), maxSize);
          map.forEach((k, v) -> {
                keyCodec.encode(output, k);
                valueCodec.encode(output, v);
              });
        }
        
        public M decode(B input) {
          int count = ByteBufCodecs.readCount((ByteBuf)input, maxSize);
          Map<K, V> map = constructor.apply(Math.min(count, 65536));
          for (int i = 0; i < count; i++) {
            K key = keyCodec.decode(input);
            V value = valueCodec.decode(input);
            map.put(key, value);
          } 
          return (M)map;
        }
      };
  }
  
  static <B extends ByteBuf, L, R> StreamCodec<B, Either<L, R>> either(final StreamCodec<? super B, L> leftCodec, final StreamCodec<? super B, R> rightCodec) {
    return new StreamCodec<>() {
        public Either<L, R> decode(B input) {
          if (input.readBoolean())
            return Either.left(leftCodec.decode(input)); 
          return Either.right(rightCodec.decode(input));
        }
        
        public void encode(B output, Either<L, R> value) {
          value.ifLeft(left -> {
                output.writeBoolean(true);
                leftCodec.encode(output, left);
              }).ifRight(right -> {
                output.writeBoolean(false);
                rightCodec.encode(output, right);
              });
        }
      };
  }
  
  static <B extends ByteBuf, V> StreamCodec.CodecOperation<B, V, V> lengthPrefixed(final int maxSize, final BiFunction<B, ByteBuf, B> decorator) {
    return original -> new StreamCodec<>() {
        public V decode(B input) {
          int size = VarInt.read((ByteBuf)input);
          if (size > maxSize)
            throw new DecoderException("Buffer size " + size + " is larger than allowed limit of " + maxSize); 
          int index = input.readerIndex();
          ByteBuf byteBuf = decorator.apply(input, input.slice(index, size));
          input.readerIndex(index + size);
          return original.decode(byteBuf);
        }
        
        public void encode(B output, V value) {
          ByteBuf byteBuf = decorator.apply(output, output.alloc().buffer());
          try {
            original.encode(byteBuf, value);
            int size = byteBuf.readableBytes();
            if (size > maxSize)
              throw new EncoderException("Buffer size " + size + " is  larger than allowed limit of " + maxSize); 
            VarInt.write((ByteBuf)output, size);
            output.writeBytes(byteBuf);
          } finally {
            byteBuf.release();
          } 
        }
      };
  }
  
  static <V> StreamCodec.CodecOperation<ByteBuf, V, V> lengthPrefixed(int maxSize) {
    return lengthPrefixed(maxSize, (parent, child) -> child);
  }
  
  static <V> StreamCodec.CodecOperation<RegistryFriendlyByteBuf, V, V> registryFriendlyLengthPrefixed(int maxSize) {
    return lengthPrefixed(maxSize, (parent, child) -> new RegistryFriendlyByteBuf(child, parent.registryAccess()));
  }
  
  static <T> StreamCodec<ByteBuf, T> idMapper(final IntFunction<T> byId, final ToIntFunction<T> toId) {
    return new StreamCodec<>() {
        public T decode(ByteBuf input) {
          int id = VarInt.read(input);
          return (T)byId.apply(id);
        }
        
        public void encode(ByteBuf output, T value) {
          int id = toId.applyAsInt(value);
          VarInt.write(output, id);
        }
      };
  }
  
  static <T> StreamCodec<ByteBuf, T> idMapper(IdMap<T> mapper) {
    Objects.requireNonNull(mapper);
    Objects.requireNonNull(mapper);
    return idMapper(mapper::byIdOrThrow, mapper::getIdOrThrow);
  }
  
  private static <T, R> StreamCodec<RegistryFriendlyByteBuf, R> registry(final ResourceKey<? extends Registry<T>> registryKey, final Function<Registry<T>, IdMap<R>> mapExtractor) {
    return new StreamCodec<>() {
        private IdMap<R> getRegistryOrThrow(RegistryFriendlyByteBuf input) {
          return (IdMap<R>)mapExtractor.apply((T)input.registryAccess().lookupOrThrow(registryKey));
        }
        
        public R decode(RegistryFriendlyByteBuf input) {
          int id = VarInt.read(input);
          return getRegistryOrThrow(input).byIdOrThrow(id);
        }
        
        public void encode(RegistryFriendlyByteBuf output, R value) {
          int id = getRegistryOrThrow(output).getIdOrThrow(value);
          VarInt.write(output, id);
        }
      };
  }
  
  static <T> StreamCodec<RegistryFriendlyByteBuf, T> registry(ResourceKey<? extends Registry<T>> registryKey) {
    return registry(registryKey, r -> r);
  }
  
  static <T> StreamCodec<RegistryFriendlyByteBuf, Holder<T>> holderRegistry(ResourceKey<? extends Registry<T>> registryKey) {
    return registry(registryKey, Registry::asHolderIdMap);
  }
  
  static <T> StreamCodec<RegistryFriendlyByteBuf, Holder<T>> holder(final ResourceKey<? extends Registry<T>> registryKey, final StreamCodec<? super RegistryFriendlyByteBuf, T> directCodec) {
    return new StreamCodec<>() {
        private static final int DIRECT_HOLDER_ID = 0;
        
        private IdMap<Holder<T>> getRegistryOrThrow(RegistryFriendlyByteBuf input) {
          return input.registryAccess().<T>lookupOrThrow((ResourceKey)registryKey).asHolderIdMap();
        }
        
        public Holder<T> decode(RegistryFriendlyByteBuf input) {
          int id = VarInt.read(input);
          if (id == 0)
            return Holder.direct(directCodec.decode(input)); 
          return getRegistryOrThrow(input).byIdOrThrow(id - 1);
        }
        
        public void encode(RegistryFriendlyByteBuf output, Holder<T> holder) {
          int id;
          switch (holder.kind()) {
            case REFERENCE:
              id = getRegistryOrThrow(output).getIdOrThrow(holder);
              VarInt.write(output, id + 1);
              break;
            case DIRECT:
              VarInt.write(output, 0);
              directCodec.encode(output, holder.value());
              break;
          } 
        }
      };
  }
  
  static <T> StreamCodec<RegistryFriendlyByteBuf, HolderSet<T>> holderSet(final ResourceKey<? extends Registry<T>> registryKey) {
    return new StreamCodec<>() {
        private static final int NAMED_SET = -1;
        
        private final StreamCodec<RegistryFriendlyByteBuf, Holder<T>> holderCodec = ByteBufCodecs.holderRegistry((ResourceKey)registryKey);
        
        public HolderSet<T> decode(RegistryFriendlyByteBuf input) {
          int count = VarInt.read(input) - 1;
          if (count == -1) {
            Registry<T> registry = input.registryAccess().lookupOrThrow((ResourceKey)registryKey);
            return registry.get(TagKey.create((ResourceKey)registryKey, Identifier.STREAM_CODEC.decode(input))).orElseThrow();
          } 
          List<Holder<T>> holders = new ArrayList<>(Math.min(count, 65536));
          for (int i = 0; i < count; i++)
            holders.add(this.holderCodec.decode(input)); 
          return HolderSet.direct(holders);
        }
        
        public void encode(RegistryFriendlyByteBuf output, HolderSet<T> value) {
          Optional<TagKey<T>> key = value.unwrapKey();
          if (key.isPresent()) {
            VarInt.write(output, 0);
            Identifier.STREAM_CODEC.encode(output, key.get().location());
          } else {
            VarInt.write(output, value.size() + 1);
            for (Holder<T> holder : (Iterable<Holder<T>>)value)
              this.holderCodec.encode(output, holder); 
          } 
        }
      };
  }
  
  public static final StreamCodec<ByteBuf, PropertyMap> GAME_PROFILE_PROPERTIES = new StreamCodec<>() {
      public PropertyMap decode(ByteBuf input) {
        int propertyCount = ByteBufCodecs.readCount(input, 16);
        ImmutableMultimap.Builder<String, Property> result = ImmutableMultimap.builder();
        for (int i = 0; i < propertyCount; i++) {
          String name = Utf8String.read(input, 64);
          String value = Utf8String.read(input, 32767);
          String signature = FriendlyByteBuf.<String, ByteBuf>readNullable(input, in -> Utf8String.read(in, 1024));
          Property property = new Property(name, value, signature);
          result.put(property.name(), property);
        } 
        return new PropertyMap((Multimap)result.build());
      }
      
      public void encode(ByteBuf output, PropertyMap properties) {
        ByteBufCodecs.writeCount(output, properties.size(), 16);
        for (Property property : (Iterable<Property>)properties.values()) {
          Utf8String.write(output, property.name(), 64);
          Utf8String.write(output, property.value(), 32767);
          FriendlyByteBuf.writeNullable(output, property.signature(), (out, signature) -> Utf8String.write(out, signature, 1024));
        } 
      }
    };
  
  public static final StreamCodec<ByteBuf, String> PLAYER_NAME = stringUtf8(16);
  
  public static final StreamCodec<ByteBuf, GameProfile> GAME_PROFILE = StreamCodec.composite(UUIDUtil.STREAM_CODEC, GameProfile::id, PLAYER_NAME, GameProfile::name, GAME_PROFILE_PROPERTIES, GameProfile::properties, GameProfile::new);
  
  public static final StreamCodec<ByteBuf, Integer> RGB_COLOR = new StreamCodec<>() {
      public Integer decode(ByteBuf input) {
        return ARGB.color(
            input.readByte() & 0xFF, 
            input.readByte() & 0xFF, 
            input.readByte() & 0xFF);
      }
      
      public void encode(ByteBuf output, Integer value) {
        output.writeByte(ARGB.red(value.intValue()));
        output.writeByte(ARGB.green(value.intValue()));
        output.writeByte(ARGB.blue(value.intValue()));
      }
    };
  
  static StreamCodec<ByteBuf, JsonElement> lenientJson(final int maxStringLength) {
    return new StreamCodec<>() {
        private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
        
        public JsonElement decode(ByteBuf input) {
          String payload = Utf8String.read(input, maxStringLength);
          try {
            return LenientJsonParser.parse(payload);
          } catch (JsonSyntaxException e) {
            throw new DecoderException("Failed to parse JSON", e);
          } 
        }
        
        public void encode(ByteBuf output, JsonElement value) {
          String payload = GSON.toJson(value);
          Utf8String.write(output, payload, maxStringLength);
        }
      };
  }
}
