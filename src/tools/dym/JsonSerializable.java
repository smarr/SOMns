package tools.dym;

import com.google.gson.JsonElement;


public interface JsonSerializable {
  JsonElement toJson();
}
