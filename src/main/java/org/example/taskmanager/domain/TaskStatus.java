package org.example.taskmanager.domain;

import java.util.EnumSet;
import java.util.Set;

public enum TaskStatus {
   TODO {
      @Override
      public Set<TaskStatus> allowedTransitions() {
         return EnumSet.of(IN_PROGRESS,CANCELED);
      }
   },
   IN_PROGRESS {
      @Override
      public Set<TaskStatus> allowedTransitions() {
         return EnumSet.of(TODO,DONE,CANCELED);
      }
   },
   DONE {
      @Override
      public Set<TaskStatus> allowedTransitions() {
         return EnumSet.noneOf(TaskStatus.class);
      }
   },
   CANCELED {
      @Override
      public Set<TaskStatus> allowedTransitions() {
         return EnumSet.noneOf(TaskStatus.class);
      }
   };

   public abstract Set<TaskStatus> allowedTransitions();

   public boolean canTransitionTo(TaskStatus target) {
      return allowedTransitions().contains(target);
   }

   public boolean isFinal() {
      return allowedTransitions().isEmpty();
   }

}
